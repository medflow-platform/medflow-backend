package com.medflow.hospitalservice.service;

import com.medflow.hospitalservice.dto.GlobalAssignmentAnalysisResponse;
import com.medflow.hospitalservice.dto.GlobalAssignmentIssueItem;
import com.medflow.hospitalservice.dto.GlobalAssignmentIssues;
import com.medflow.hospitalservice.entity.Room;
import com.medflow.hospitalservice.entity.Staff;
import com.medflow.hospitalservice.entity.enums.StaffRole;
import com.medflow.hospitalservice.repository.RoomRepository;
import com.medflow.hospitalservice.repository.StaffRepository;
import com.medflow.hospitalservice.repository.RoomStaffRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class AssignmentCriticalFixService {
    private final RoomRepository roomRepository;
    private final StaffRepository staffRepository;
    private final RoomStaffRepository roomStaffRepository;

    /**
     * Find an available room for a staff member, not the current room, same
     * department, and with available capacity.
     */
    public Optional<Room> findAvailableRoom(Staff staff, Room currentRoom, List<Room> rooms) {
        Map<UUID, Integer> projectedRoomLoads = rooms.stream()
            .collect(Collectors.toMap(Room::getId, r -> r.getAssignedStaff().size()));
        return findAvailableRoom(staff, currentRoom, rooms, projectedRoomLoads);
        }

        private Optional<Room> findAvailableRoom(Staff staff, Room currentRoom, List<Room> rooms,
            Map<UUID, Integer> projectedRoomLoads) {
        if (staff.getDepartment() == null)
            return Optional.empty();
        return rooms.stream()
                .filter(r -> r.getDepartment() != null
                        && r.getDepartment().getId().equals(staff.getDepartment().getId()))
                .filter(r -> !r.getId().equals(currentRoom.getId()))
            .filter(r -> projectedRoomLoads.getOrDefault(r.getId(), 0) < (r.getCapacity() != null ? r.getCapacity() : 1))
            .sorted(Comparator.comparingInt(r -> projectedRoomLoads.getOrDefault(r.getId(), 0)))
                .findFirst();
    }

    /**
     * Generate a list of critical fix actions for overloaded rooms.
     */
    public List<Map<String, Object>> generateCriticalFixes(GlobalAssignmentAnalysisResponse analysis,
            List<Room> allRooms, List<Staff> allStaff) {
        List<Map<String, Object>> fixes = new ArrayList<>();
        GlobalAssignmentIssues issues = analysis.getIssues();
        if (issues == null || issues.getCritical() == null)
            return fixes;

        Map<UUID, Integer> projectedRoomLoads = allRooms.stream()
            .collect(Collectors.toMap(Room::getId, r -> r.getAssignedStaff().size()));

        // Track which staff are already planned for moves in this batch
        Set<UUID> plannedStaff = new HashSet<>();

        for (GlobalAssignmentIssueItem issue : issues.getCritical()) {
            if (issue.getWhat() != null && issue.getWhat().toLowerCase().contains("capacity")) {
                // Find the overloaded room
                String roomName = issue.getWhere();
                Room overloadedRoom = allRooms.stream()
                        .filter(r -> ("Room #" + r.getRoomNumber()).equalsIgnoreCase(roomName) ||
                                (r.getRoomNumber() != null && r.getRoomNumber().equalsIgnoreCase(roomName)))
                        .findFirst().orElse(null);
                if (overloadedRoom == null)
                    continue;
                // Get assigned staff
                List<Staff> assigned = overloadedRoom.getAssignedStaff().stream()
                        .map(rs -> rs.getStaff())
                        .collect(Collectors.toList());
                // Prefer nurse, else any
                Staff toMove = assigned.stream().filter(s -> s.getRole() == StaffRole.NURSE && !plannedStaff.contains(s.getId())).findFirst()
                        .orElse(assigned.stream().filter(s -> !plannedStaff.contains(s.getId())).findFirst().orElse(null));
                if (toMove == null)
                    continue;
                // Find available room
                Optional<Room> targetRoom = findAvailableRoom(toMove, overloadedRoom, allRooms, projectedRoomLoads);
                if (targetRoom.isPresent()) {
                    Map<String, Object> fix = new LinkedHashMap<>();
                    fix.put("staffId", toMove.getId());
                    fix.put("fromRoomId", overloadedRoom.getId());
                    fix.put("toRoomId", targetRoom.get().getId());
                    fix.put("staffName", toMove.getFirstName() + " " + toMove.getLastName());
                    fix.put("fromRoom", overloadedRoom.getRoomNumber());
                    fix.put("toRoom", targetRoom.get().getRoomNumber());
                    fixes.add(fix);
                    plannedStaff.add(toMove.getId());

                        UUID fromRoomId = overloadedRoom.getId();
                        UUID toRoomId = targetRoom.get().getId();
                        projectedRoomLoads.put(fromRoomId,
                            Math.max(0, projectedRoomLoads.getOrDefault(fromRoomId, 0) - 1));
                        projectedRoomLoads.put(toRoomId, projectedRoomLoads.getOrDefault(toRoomId, 0) + 1);
                } else {
                    // No valid room found, log reason
                    Map<String, Object> fail = new LinkedHashMap<>();
                    fail.put("reason",
                            "No available room for staff " + toMove.getId() + " from room " + overloadedRoom.getId());
                    fixes.add(fail);
                }
            }
        }
        return fixes;
    }
}
