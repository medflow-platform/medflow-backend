package com.medflow.hospitalservice.service;

import com.medflow.hospitalservice.dto.AutoAssignResultDTO;
import com.medflow.hospitalservice.dto.IntentType;
import com.medflow.hospitalservice.dto.StaffWorkloadValidationResponse;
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
public class AssignmentService {

    private final AutoAssignService autoAssignService;
    private final StaffRepository staffRepository;
    private final RoomRepository roomRepository;
    private final RoomStaffRepository roomStaffRepository;
    private final TaskRepository taskRepository;
    private final TaskService taskService;
    private final StaffWorkloadService staffWorkloadService;

    public AutoAssignResultDTO executeAction(IntentType intent, UUID hospitalId, Map<String, Object> parameters) {
        if (intent == IntentType.REASSIGN) {
            UUID roomId = parseUuid(parameters == null ? null : parameters.get("roomId"));
            if (roomId != null) {
                return autoAssignService.autoAssignStaffToRoom(hospitalId, roomId);
            }
            return autoAssignService.autoAssignStaffToRooms(hospitalId);
        }

        if (intent == IntentType.FIX_CRITICAL || intent == IntentType.OPTIMIZE) {
            return autoAssignService.autoAssignStaffToRooms(hospitalId);
        }

        throw new IllegalArgumentException("Unsupported assignment action: " + intent);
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

        if (!roomStaffRepository.existsByRoomIdAndStaffId(fromRoomId, staffId)) {
            throw new BadRequestException("Staff is not assigned to the source room.");
        }

        List<Room> currentRooms = roomRepository.findByAssignedStaff_Staff(staff);
        List<Room> projectedRooms = new ArrayList<>(currentRooms.stream()
                .filter(room -> room.getId() == null || !room.getId().equals(fromRoomId))
                .collect(Collectors.toList()));
        if (projectedRooms.stream().noneMatch(room -> room.getId() != null && room.getId().equals(toRoomId))) {
            projectedRooms.add(toRoom);
        }

        StaffWorkloadValidationResponse validation = staffWorkloadService.evaluateProjectedLoad(staff, projectedRooms);
        if (validation.getStatus() == StaffWorkloadValidationResponse.ValidationStatus.BLOCKED) {
            throw new BadRequestException(validation.getMessage());
        }

        roomStaffRepository.deleteById(new RoomStaffId(fromRoomId, staffId));
        if (!roomStaffRepository.existsByRoomIdAndStaffId(toRoomId, staffId)) {
            roomStaffRepository.save(RoomStaff.builder()
                    .room(toRoom)
                    .staff(staff)
                    .build());
        }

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
