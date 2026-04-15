package com.medflow.hospitalservice.service;
import lombok.extern.slf4j.Slf4j;

import com.medflow.hospitalservice.dto.StaffWorkloadValidationResponse;
import com.medflow.hospitalservice.dto.GlobalAssignmentAnalysisResponse;
import com.medflow.hospitalservice.entity.Room;
import com.medflow.hospitalservice.entity.RoomStaff;
import com.medflow.hospitalservice.entity.RoomStaffId;
import com.medflow.hospitalservice.entity.Staff;
import com.medflow.hospitalservice.entity.enums.TaskOrigin;
import com.medflow.hospitalservice.exception.BadRequestException;
import com.medflow.hospitalservice.exception.ResourceNotFoundException;
import com.medflow.hospitalservice.repository.RoomRepository;
import com.medflow.hospitalservice.repository.RoomStaffRepository;
import com.medflow.hospitalservice.repository.StaffRepository;
import com.medflow.hospitalservice.repository.TaskRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class AssignmentService {
    private final AutoAssignService autoAssignService;
    private final StaffRepository staffRepository;
    private final RoomRepository roomRepository;
    private final RoomStaffRepository roomStaffRepository;
    private final TaskRepository taskRepository;
    private final TaskService taskService;
    private final StaffWorkloadService staffWorkloadService;


    // Inject critical fix service
    private final AssignmentCriticalFixService assignmentCriticalFixService;

    @Transactional
    public Map<String, Object> executeFixCritical(UUID hospitalId, AssignmentAnalysisService assignmentAnalysisService) {
        // 1. Analyze current state
        GlobalAssignmentAnalysisResponse analysis = assignmentAnalysisService.analyzeGlobal(hospitalId);
        List<Room> allRooms = roomRepository.findByHospitalId(hospitalId);
        List<Staff> allStaff = staffRepository.findByHospitalId(hospitalId);

        // 2. Generate fixes
        List<Map<String, Object>> fixes = assignmentCriticalFixService.generateCriticalFixes(analysis, allRooms, allStaff);
        List<Map<String, Object>> changes = new ArrayList<>();
        List<String> blockedReasons = new ArrayList<>();

        // Track room assignments to avoid overflow in multiple moves
        Map<UUID, Integer> roomCurrentCounts = allRooms.stream()
                .collect(Collectors.toMap(Room::getId, r -> r.getAssignedStaff().size()));
        Map<UUID, Integer> roomCapacities = allRooms.stream()
                .collect(Collectors.toMap(Room::getId, r -> r.getCapacity() != null ? r.getCapacity() : 1));

        for (Map<String, Object> fix : fixes) {
            if (fix.containsKey("staffId") && fix.containsKey("fromRoomId") && fix.containsKey("toRoomId")) {
                UUID staffId = (UUID) fix.get("staffId");
                UUID fromRoomId = (UUID) fix.get("fromRoomId");
                UUID toRoomId = (UUID) fix.get("toRoomId");
                log.info("Executing fix: staffId={} fromRoom={} toRoom={}", staffId, fromRoomId, toRoomId);

                // Check projected room capacity
                int projectedCount = roomCurrentCounts.getOrDefault(toRoomId, 0) + 1;
                int capacity = roomCapacities.getOrDefault(toRoomId, 1);
                if (projectedCount > capacity) {
                    blockedReasons.add("Skipping move: target room " + toRoomId + " would overflow (" + projectedCount + "/" + capacity + ")");
                    continue;
                }

                try {
                    Map<String, Object> result = reassign(hospitalId, staffId, fromRoomId, toRoomId);
                    changes.add(result);
                    // Update room counts
                    roomCurrentCounts.put(fromRoomId, roomCurrentCounts.getOrDefault(fromRoomId, 1) - 1);
                    roomCurrentCounts.put(toRoomId, projectedCount);
                } catch (Exception ex) {
                    blockedReasons.add("Failed to reassign: " + ex.getMessage());
                }
            } else if (fix.containsKey("reason")) {
                blockedReasons.add((String) fix.get("reason"));
            }
        }

        // 4. Rerun analysis (ensure fresh DB state)
        GlobalAssignmentAnalysisResponse newAnalysis = assignmentAnalysisService.analyzeGlobal(hospitalId);

        // 5. Build response
        String message = !changes.isEmpty() ? "Fix applied successfully" :
                (blockedReasons.isEmpty() ? "No executable critical fixes were available" : blockedReasons.get(0));
        Map<String, Object> response = new LinkedHashMap<>();
        response.put("changes", changes);
        response.put("blockedReasons", blockedReasons);
        response.put("newAnalysis", newAnalysis);
        response.put("message", message);
        return response;
    }

    @Transactional
    public Map<String, Object> reassign(UUID hospitalId, UUID staffId, UUID fromRoomId, UUID toRoomId) {
        if (hospitalId == null) {
            throw new BadRequestException("Hospital id is required.");
        }
        if (staffId == null || fromRoomId == null || toRoomId == null) {
            throw new BadRequestException("staffId, fromRoomId, and toRoomId are required.");
        }
        if (fromRoomId.equals(toRoomId)) {
            throw new BadRequestException("Source and target rooms must be different.");
        }

        Staff staff = staffRepository.findById(staffId)
                .orElseThrow(() -> new ResourceNotFoundException("Staff not found with id: " + staffId));
        Room fromRoom = roomRepository.findById(fromRoomId)
                .orElseThrow(() -> new ResourceNotFoundException("Source room not found with id: " + fromRoomId));
        Room toRoom = roomRepository.findById(toRoomId)
                .orElseThrow(() -> new ResourceNotFoundException("Target room not found with id: " + toRoomId));

        validateHospitalMembership(hospitalId, staff, fromRoom, toRoom);


        // Find the assignment by staffId and fromRoomId
        RoomStaff assignment = roomStaffRepository.findById(new RoomStaffId(fromRoomId, staffId))
            .orElseThrow(() -> new BadRequestException("Assignment not found for staff " + staffId + " in room " + fromRoomId));

        // RoomStaff uses a composite PK (roomId, staffId), so reassignment must be
        // delete + recreate instead of mutating key fields.
        roomStaffRepository.delete(assignment);

        RoomStaff newAssignment = new RoomStaff();
        newAssignment.setRoom(toRoom);
        newAssignment.setStaff(staff);

        log.info("Recreating assignment: staffId={} fromRoomId={} toRoomId={}", staffId, fromRoomId, toRoomId);
        roomStaffRepository.save(newAssignment);

        taskRepository.deleteByAssignedStaffAndRoomIdAndOriginAndTitleStartingWith(
                staff,
                fromRoomId,
                TaskOrigin.SYSTEM,
                "Initial Room Assessment");

        taskService.createSystemTask(
                "Room Reassignment - Room #" + toRoom.getRoomNumber(),
                "Reassigned room from " + safeRoomName(fromRoom) + " to " + safeRoomName(toRoom) + ".",
                staff,
                toRoomId,
                null);

        Map<String, Object> change = new LinkedHashMap<>();
        change.put("status", "SUCCESS");
        change.put("staffId", staffId.toString());
        change.put("staffName", safeStaffName(staff));
        change.put("fromRoomId", fromRoomId.toString());
        change.put("fromRoomName", safeRoomName(fromRoom));
        change.put("toRoomId", toRoomId.toString());
        change.put("toRoomName", safeRoomName(toRoom));
        change.put("message", "Reassigned staff to the target room.");
        // Log DB update
        log.info("Reassigned staff {} from room {} to room {}", staffId, fromRoomId, toRoomId);
        // Validate DB update
        int fromCount = roomStaffRepository.findByRoomId(fromRoomId).size();
        int toCount = roomStaffRepository.findByRoomId(toRoomId).size();
        log.info("Room {} assignment count after move: {} | Room {} assignment count after move: {}", fromRoomId, fromCount, toRoomId, toCount);
        return change;
    }

    private UUID parseUuid(Object value) {
        if (value == null) {
            return null;
        }

        String text = String.valueOf(value).trim();
        if (!StringUtils.hasText(text)) {
            return null;
        }

        try {
            return UUID.fromString(text);
        } catch (IllegalArgumentException ex) {
            return null;
        }
    }

    private void validateHospitalMembership(UUID hospitalId, Staff staff, Room fromRoom, Room toRoom) {
        if (staff.getHospital() == null || staff.getHospital().getId() == null
                || !hospitalId.equals(staff.getHospital().getId())) {
            throw new BadRequestException("Staff does not belong to this hospital.");
        }
        if (fromRoom.getHospital() == null || fromRoom.getHospital().getId() == null
                || !hospitalId.equals(fromRoom.getHospital().getId())) {
            throw new BadRequestException("Source room does not belong to this hospital.");
        }
        if (toRoom.getHospital() == null || toRoom.getHospital().getId() == null
                || !hospitalId.equals(toRoom.getHospital().getId())) {
            throw new BadRequestException("Target room does not belong to this hospital.");
        }
    }

    private String safeStaffName(Staff staff) {
        String first = staff.getFirstName() == null ? "" : staff.getFirstName().trim();
        String last = staff.getLastName() == null ? "" : staff.getLastName().trim();
        String full = (first + " " + last).trim();
        return full.isBlank() ? "Staff " + staff.getId() : full;
    }

    private String safeRoomName(Room room) {
        if (room == null) {
            return "Unknown room";
        }
        if (StringUtils.hasText(room.getRoomNumber())) {
            return "Room #" + room.getRoomNumber();
        }
        return "Room " + room.getId();
    }
}
