package com.medflow.hospitalservice.service.impl;

import com.medflow.hospitalservice.dto.StaffAssignedRoomResponse;
import com.medflow.hospitalservice.dto.StaffAssignedBedResponse;
import com.medflow.hospitalservice.dto.AssignmentRecommendationResponse;
import com.medflow.hospitalservice.dto.StaffDetailResponse;
import com.medflow.hospitalservice.dto.StaffReassignmentRequest;
import com.medflow.hospitalservice.dto.StaffReassignmentResponse;
import com.medflow.hospitalservice.dto.StaffWorkloadValidationResponse;
import com.medflow.hospitalservice.entity.Department;
import com.medflow.hospitalservice.entity.Hospital;
import com.medflow.hospitalservice.entity.Room;
import com.medflow.hospitalservice.entity.RoomStaff;
import com.medflow.hospitalservice.entity.Staff;
import com.medflow.hospitalservice.entity.BedStaff;
import com.medflow.hospitalservice.entity.StaffLoadConfig;
import com.medflow.hospitalservice.entity.enums.StaffRole;
import com.medflow.hospitalservice.entity.enums.StaffStatus;
import com.medflow.hospitalservice.entity.enums.TaskOrigin;
import com.medflow.hospitalservice.exception.BadRequestException;
import com.medflow.hospitalservice.exception.ResourceNotFoundException;
import com.medflow.hospitalservice.mapper.StaffMapper;
import com.medflow.hospitalservice.repository.RoomRepository;
import com.medflow.hospitalservice.repository.StaffRepository;
import com.medflow.hospitalservice.repository.BedRepository;
import com.medflow.hospitalservice.repository.BedStaffRepository;
import com.medflow.hospitalservice.security.JwtClaimsExtractor;
import com.medflow.hospitalservice.service.StaffLoadConfigService;
import com.medflow.hospitalservice.service.StaffWorkloadService;
import com.medflow.hospitalservice.service.StaffService;
import com.medflow.hospitalservice.service.TaskService;
import com.medflow.hospitalservice.repository.TaskRepository;
import com.medflow.hospitalservice.entity.Task;
import com.medflow.hospitalservice.service.integration.UserProvisioningClient;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.client.RestClientException;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.Comparator;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class StaffServiceImpl implements StaffService {

    private static final String INITIAL_ROOM_ASSESSMENT_TITLE_PREFIX = "Initial Room Assessment";

    private final StaffRepository repository;
    private final RoomRepository roomRepository;
    private final BedRepository bedRepository;
    private final BedStaffRepository bedStaffRepository;
    private final JwtClaimsExtractor jwtClaimsExtractor;
    private final UserProvisioningClient userProvisioningClient;
    private final TransactionTemplate transactionTemplate;
    private final TaskService taskService;
    private final TaskRepository taskRepository;
    private final StaffWorkloadService staffWorkloadService;
    private final StaffLoadConfigService staffLoadConfigService;

    @Override
    public Staff create(Staff staff) {
        Staff saved = repository.save(staff);
        if (saved.getRole() == com.medflow.hospitalservice.entity.enums.StaffRole.NURSE ||
                saved.getRole() == com.medflow.hospitalservice.entity.enums.StaffRole.DOCTOR) {
            autoAssignStaff(saved);
        }
        return saved;
    }

    @Override
    public List<Staff> getAll() {
        return repository.findAll();
    }

    @Override
    public List<Staff> getByHospital(Hospital hospital) {
        return repository.findByHospital(hospital);
    }

    @Override
    public List<Staff> getByDepartment(Department department) {
        return repository.findByDepartment(department);
    }

    @Override
    public Staff getById(UUID id) {
        UUID hospitalId = jwtClaimsExtractor.getHospitalId();
        if (hospitalId == null) {
            throw new SecurityException("HospitalId not found in token. Access denied.");
        }

        return repository.findByIdAndHospitalId(id, hospitalId)
                .orElseThrow(() -> new ResourceNotFoundException("Staff not found with id: " + id));
    }

    @Override
    public Optional<Staff> getByUserId(UUID userId) {
        return repository.findByUserId(userId);
    }

    @Override
    public void updateDefaultPasswordFlagByUserId(UUID userId, boolean isUsingDefaultPassword) {
        Staff staff = repository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Staff not found for userId: " + userId));
        staff.setUsingDefaultPassword(isUsingDefaultPassword);
        repository.save(staff);
    }

    @Override
    public Staff getByIdAndHospital(UUID id, Hospital hospital) {
        return repository.findByIdAndHospital(id, hospital)
                .orElseThrow(() -> new ResourceNotFoundException("Staff not found with id: " + id));
    }

    @Override
    public Staff update(UUID id, Staff staff) {
        Staff existing = getById(id);
        existing.setUserId(staff.getUserId());
        existing.setFirstName(staff.getFirstName());
        existing.setLastName(staff.getLastName());
        existing.setHospital(staff.getHospital());
        existing.setDepartment(staff.getDepartment());
        existing.setRole(staff.getRole());
        existing.setEmploymentType(staff.getEmploymentType());
        existing.setStatus(staff.getStatus());
        return repository.save(existing);
    }

    @Override
    public Staff update(UUID id, Staff staff, Hospital hospital) {
        Staff existing = getByIdAndHospital(id, hospital);
        existing.setUserId(staff.getUserId());
        existing.setFirstName(staff.getFirstName());
        existing.setLastName(staff.getLastName());
        existing.setHospital(hospital);
        existing.setDepartment(staff.getDepartment());
        existing.setRole(staff.getRole());
        existing.setEmploymentType(staff.getEmploymentType());
        existing.setStatus(staff.getStatus());
        return repository.save(existing);
    }

    @Override
    public void delete(UUID id) {
        UUID hospitalId = jwtClaimsExtractor.getHospitalId();
        if (hospitalId == null) {
            throw new SecurityException("HospitalId not found in token. Access denied.");
        }

        UUID userId = transactionTemplate.execute(status -> {
            Staff staff = repository.findByIdAndHospitalId(id, hospitalId)
                    .orElseThrow(() -> new ResourceNotFoundException("Staff not found with id: " + id));
            return deleteStaffWithCleanup(staff);
        });

        deleteUserAfterStaffCommit(userId, null);
    }

    @Override
    public void delete(UUID id, Hospital hospital) {
        delete(id, hospital, null);
    }

    @Override
    public void delete(UUID id, Hospital hospital, String authorizationHeader) {
        UUID userId = transactionTemplate.execute(status -> {
            Staff staff = getByIdAndHospital(id, hospital);
            return deleteStaffWithCleanup(staff);
        });

        deleteUserAfterStaffCommit(userId, authorizationHeader);
    }

    @Override
    public StaffDetailResponse getDetail(UUID id, Hospital hospital) {
        Staff staff = getByIdAndHospital(id, hospital);
        List<Room> assignedRooms = roomRepository.findByAssignedStaff_StaffId(staff.getId());
        List<BedStaff> assignedBedLinks = bedStaffRepository.findByStaff(staff);

        // For nurses, room visibility should also include rooms reached via bed-level
        // assignments.
        Map<UUID, Room> assignedRoomMap = new LinkedHashMap<>();
        assignedRooms.forEach(room -> assignedRoomMap.put(room.getId(), room));

        if (staff.getRole() == StaffRole.NURSE) {
            assignedBedLinks.stream()
                    .map(link -> link.getBed() != null ? link.getBed().getRoom() : null)
                    .filter(room -> room != null && room.getId() != null)
                    .forEach(room -> assignedRoomMap.putIfAbsent(room.getId(), room));
        }

        List<StaffAssignedRoomResponse> roomResponses = assignedRoomMap.values().stream()
                .map(room -> StaffAssignedRoomResponse.builder()
                        .roomId(room.getId())
                        .roomNumber(room.getRoomNumber())
                        .roomStatus(room.getStatus())
                        .floorId(room.getFloor() != null ? room.getFloor().getId() : null)
                        .floorName(room.getFloor() != null ? room.getFloor().getName() : null)
                        .departmentId(room.getDepartment() != null ? room.getDepartment().getId() : null)
                        .departmentName(room.getDepartment() != null ? room.getDepartment().getName() : null)
                        .build())
                .sorted(Comparator.comparing(r -> r.getRoomNumber() == null ? "" : r.getRoomNumber()))
                .collect(Collectors.toList());

        List<StaffAssignedBedResponse> bedResponses = assignedBedLinks.stream()
                .map(link -> StaffAssignedBedResponse.builder()
                        .bedId(link.getBed().getId())
                        .bedLabel(link.getBed().getLabel())
                        .bedStatus(link.getBed().getStatus())
                        .roomId(link.getBed().getRoom() != null ? link.getBed().getRoom().getId() : null)
                        .roomNumber(link.getBed().getRoom() != null ? link.getBed().getRoom().getRoomNumber() : null)
                        .build())
                .sorted(Comparator
                        .comparing((StaffAssignedBedResponse b) -> b.getRoomNumber() == null ? "" : b.getRoomNumber())
                        .thenComparing(b -> b.getBedLabel() == null ? "" : b.getBedLabel()))
                .collect(Collectors.toList());

        long distinctDepartments = roomResponses.stream()
                .map(StaffAssignedRoomResponse::getDepartmentId)
                .filter(departmentId -> departmentId != null)
                .collect(Collectors.toCollection(LinkedHashSet::new))
                .size();

        String summary = "Assigned to " + roomResponses.size() + " room(s)";
        if (distinctDepartments > 0) {
            summary += " across " + distinctDepartments + " department(s)";
        }
        summary += ".";

        return StaffDetailResponse.builder()
                .staff(StaffMapper.toResponse(staff))
                .assignedRooms(roomResponses)
                .assignedBeds(bedResponses)
                .assignedRoomCount(roomResponses.size())
                .activitySummary(summary)
                .build();
    }

    @Override
    @Transactional
    public List<Room> assignRooms(UUID id, Hospital hospital, List<UUID> roomIds) {
        Staff staff = getByIdAndHospital(id, hospital);

        List<UUID> uniqueRoomIds = roomIds == null
                ? List.of()
                : new ArrayList<>(new LinkedHashSet<>(roomIds));

        List<Room> targetRooms = resolveTargetRooms(uniqueRoomIds, hospital);

        StaffWorkloadValidationResponse validation = staffWorkloadService.evaluateProjectedLoad(staff, targetRooms);
        if (validation.getStatus() == StaffWorkloadValidationResponse.ValidationStatus.BLOCKED) {
            throw new BadRequestException(validation.getMessage());
        }

        List<Room> existingAssignedRooms = roomRepository.findByAssignedStaff_Staff(staff);
        if (!existingAssignedRooms.isEmpty()) {
            existingAssignedRooms.forEach(room -> {
                // If the room is being unassigned
                if (targetRooms.stream().noneMatch(tr -> tr.getId().equals(room.getId()))) {
                    bedStaffRepository.deleteByStaffAndBed_RoomId(staff, room.getId());
                    clearInitialRoomAssessmentTask(staff, room.getId());
                }
                room.getAssignedStaff().removeIf(rs -> rs.getStaff().getId().equals(staff.getId()));
            });
            roomRepository.saveAll(existingAssignedRooms);
        }

        if (targetRooms.isEmpty()) {
            return List.of();
        }

        targetRooms.forEach(room -> {
            if (room.getAssignedStaff().stream().noneMatch(rs -> rs.getStaff().getId().equals(staff.getId()))) {
                room.getAssignedStaff().add(RoomStaff.builder()
                        .room(room)
                        .staff(staff)
                        .build());
            }
            // System-generated task for room assignment
            taskService.createSystemTask(
                    "Initial Room Assessment - Room #" + room.getRoomNumber(),
                    "Perform initial patient and room safety check for the newly assigned room.",
                    staff,
                    room.getId(),
                    null);
        });
        return roomRepository.saveAll(targetRooms);
    }

    @Override
    @Transactional
    public List<com.medflow.hospitalservice.entity.Bed> assignBeds(UUID id, Hospital hospital, List<UUID> bedIds) {
        Staff staff = getByIdAndHospital(id, hospital);

        if (staff.getRole() != StaffRole.NURSE) {
            throw new BadRequestException("Bed-level assignments are only supported for Nurses.");
        }

        List<UUID> uniqueBedIds = bedIds == null
                ? List.of()
                : new ArrayList<>(new LinkedHashSet<>(bedIds));

        // Clear existing bed assignments first and flush to avoid stale composite-key
        // state
        // when re-inserting links in the same transaction.
        bedStaffRepository.deleteByStaffId(staff.getId());
        bedStaffRepository.flush();

        if (uniqueBedIds.isEmpty()) {
            return List.of();
        }

        List<com.medflow.hospitalservice.entity.Bed> targetBeds = bedRepository.findAllById(uniqueBedIds);
        if (targetBeds.size() != uniqueBedIds.size()) {
            throw new BadRequestException("One or more beds were not found.");
        }

        // Verify beds belong to the hospital
        for (com.medflow.hospitalservice.entity.Bed bed : targetBeds) {
            if (bed.getRoom() == null || bed.getRoom().getHospital() == null ||
                    !bed.getRoom().getHospital().getId().equals(hospital.getId())) {
                throw new BadRequestException("One or more beds do not belong to your hospital.");
            }
        }

        List<com.medflow.hospitalservice.entity.BedStaff> newBedStaffs = targetBeds.stream()
                .map(bed -> com.medflow.hospitalservice.entity.BedStaff.builder()
                        .bed(bed)
                        .staff(staff)
                        .build())
                .collect(Collectors.toList());

        bedStaffRepository.saveAllAndFlush(newBedStaffs);
        return targetBeds;
    }

    @Override
    public StaffReassignmentResponse reassignResources(Hospital hospital, StaffReassignmentRequest request) {
        if (request.getResourceType() != StaffReassignmentRequest.ResourceType.ROOM) {
            throw new BadRequestException("Only ROOM reassignment is supported in this workflow.");
        }

        if (request.getSourceStaffId().equals(request.getTargetStaffId())) {
            throw new BadRequestException("Source and target staff must be different.");
        }

        Staff sourceStaff = getByIdAndHospital(request.getSourceStaffId(), hospital);
        Staff targetStaff = getByIdAndHospital(request.getTargetStaffId(), hospital);

        if (sourceStaff.getRole() != targetStaff.getRole()) {
            throw new BadRequestException("Reassignment requires source and target to have the same role.");
        }

        UUID sourceDepartmentId = sourceStaff.getDepartment() != null ? sourceStaff.getDepartment().getId() : null;
        UUID targetDepartmentId = targetStaff.getDepartment() != null ? targetStaff.getDepartment().getId() : null;
        if (sourceDepartmentId == null || !sourceDepartmentId.equals(targetDepartmentId)) {
            throw new BadRequestException("Reassignment requires source and target to be in the same department.");
        }

        List<UUID> roomIdsToMove = new ArrayList<>(new LinkedHashSet<>(request.getResourceIds()));
        if (roomIdsToMove.isEmpty()) {
            throw new BadRequestException("No rooms selected for reassignment.");
        }

        List<Room> roomsToMove = resolveTargetRooms(roomIdsToMove, hospital);
        List<Room> sourceCurrentRooms = roomRepository.findByAssignedStaff_Staff(sourceStaff);
        List<Room> targetCurrentRooms = roomRepository.findByAssignedStaff_Staff(targetStaff);

        for (Room room : roomsToMove) {
            boolean assignedToSource = sourceCurrentRooms.stream().anyMatch(r -> r.getId().equals(room.getId()));

            // Nurses may hold beds in a room even when room_staff does not include the
            // nurse.
            if (!assignedToSource && sourceStaff.getRole() == StaffRole.NURSE) {
                assignedToSource = bedStaffRepository.existsByStaffAndBed_RoomId(sourceStaff, room.getId());
            }

            if (!assignedToSource) {
                throw new BadRequestException("Room " + room.getRoomNumber() + " is not assigned to source staff.");
            }
        }

        List<Room> targetProjectedRooms = new ArrayList<>(targetCurrentRooms);
        for (Room room : roomsToMove) {
            if (targetProjectedRooms.stream().noneMatch(r -> r.getId().equals(room.getId()))) {
                targetProjectedRooms.add(room);
            }
        }

        StaffWorkloadValidationResponse targetValidation = staffWorkloadService.evaluateProjectedLoad(targetStaff,
                targetProjectedRooms);
        if (targetValidation.getStatus() == StaffWorkloadValidationResponse.ValidationStatus.BLOCKED) {
            throw new BadRequestException(targetValidation.getMessage());
        }

        transactionTemplate.executeWithoutResult(status -> {
            for (Room room : roomsToMove) {
                clearInitialRoomAssessmentTask(sourceStaff, room.getId());

                if (sourceStaff.getRole() == StaffRole.NURSE) {
                    List<BedStaff> sourceBedAssignments = bedStaffRepository.findByStaffAndBed_RoomId(sourceStaff,
                            room.getId());

                    for (BedStaff assignment : sourceBedAssignments) {
                        if (!bedStaffRepository.existsByBedAndStaff(assignment.getBed(), targetStaff)) {
                            bedStaffRepository.save(BedStaff.builder()
                                    .bed(assignment.getBed())
                                    .staff(targetStaff)
                                    .build());
                        }
                    }

                    if (!sourceBedAssignments.isEmpty()) {
                        bedStaffRepository.deleteByStaffAndBed_RoomId(sourceStaff, room.getId());
                        bedStaffRepository.flush();
                    }
                }

                room.getAssignedStaff().removeIf(rs -> rs.getStaff().getId().equals(sourceStaff.getId()));
                if (room.getAssignedStaff().stream()
                        .noneMatch(rs -> rs.getStaff().getId().equals(targetStaff.getId()))) {
                    room.getAssignedStaff().add(RoomStaff.builder()
                            .room(room)
                            .staff(targetStaff)
                            .build());
                }

                taskService.createSystemTask(
                        "Room Reassignment - Room #" + room.getRoomNumber(),
                        "Reassigned room from " + safeStaffName(sourceStaff) + " to " + safeStaffName(targetStaff)
                                + ".",
                        targetStaff,
                        room.getId(),
                        null);
            }
            roomRepository.saveAll(roomsToMove);
        });

        StaffDetailResponse sourceDetail = getDetail(sourceStaff.getId(), hospital);
        StaffDetailResponse targetDetail = getDetail(targetStaff.getId(), hospital);

        return StaffReassignmentResponse.builder()
                .source(sourceDetail)
                .target(targetDetail)
                .build();
    }

    @Override
    public List<AssignmentRecommendationResponse> getRecommendations(
            Hospital hospital,
            UUID sourceStaffId,
            UUID departmentId,
            StaffRole role) {
        Staff sourceStaff = getByIdAndHospital(sourceStaffId, hospital);

        StaffRole effectiveRole = role != null ? role : sourceStaff.getRole();
        if (effectiveRole == null) {
            throw new BadRequestException("Role is required for recommendations.");
        }

        UUID effectiveDepartmentId = departmentId != null
                ? departmentId
                : (sourceStaff.getDepartment() != null ? sourceStaff.getDepartment().getId() : null);

        if (effectiveDepartmentId == null) {
            return List.of();
        }

        StaffLoadConfig config = staffLoadConfigService.getByRole(effectiveRole);
        int recommendedLoad = config.getRecommendedLoad();

        return repository.findByHospital(hospital).stream()
                .filter(staff -> !staff.getId().equals(sourceStaffId))
                .filter(staff -> staff.getStatus() == StaffStatus.ACTIVE)
                .filter(staff -> staff.getRole() == effectiveRole)
                .filter(staff -> staff.getDepartment() != null
                        && effectiveDepartmentId.equals(staff.getDepartment().getId()))
                .map(staff -> {
                    int currentLoad = getCurrentLoad(staff);
                    int availableCapacity = Math.max(recommendedLoad - currentLoad, 0);
                    return AssignmentRecommendationResponse.builder()
                            .staffId(staff.getId())
                            .staffName(safeStaffName(staff))
                            .role(staff.getRole())
                            .currentLoad(currentLoad)
                            .availableCapacity(availableCapacity)
                            .recommendedScore(availableCapacity)
                            .build();
                })
                .filter(item -> item.getCurrentLoad() < recommendedLoad)
                .sorted(Comparator
                        .comparingInt(AssignmentRecommendationResponse::getCurrentLoad)
                        .thenComparing(Comparator.comparingInt(AssignmentRecommendationResponse::getAvailableCapacity)
                                .reversed())
                        .thenComparing(AssignmentRecommendationResponse::getStaffName))
                .limit(10)
                .collect(Collectors.toList());
    }

    @Override
    public StaffWorkloadValidationResponse validateRoomAssignmentWorkload(UUID id, Hospital hospital,
            List<UUID> roomIds) {
        Staff staff = getByIdAndHospital(id, hospital);

        List<UUID> uniqueRoomIds = roomIds == null
                ? List.of()
                : new ArrayList<>(new LinkedHashSet<>(roomIds));

        List<Room> targetRooms = resolveTargetRooms(uniqueRoomIds, hospital);
        return staffWorkloadService.evaluateProjectedLoad(staff, targetRooms);
    }

    @Override
    public List<Room> getRoomsForCurrentStaff(UUID userId) {
        log.info("Assigned Rooms Trace: Looking for staff with userId={}", userId);
        Optional<Staff> staffOpt = repository.findByUserId(userId);

        if (staffOpt.isEmpty()) {
            log.warn("Assigned Rooms Trace: No staff record found for userId={}", userId);
            return List.of();
        }

        Staff staff = staffOpt.get();
        List<Room> rooms = roomRepository.findByAssignedStaff_Staff(staff);
        log.info("Assigned Rooms Trace: Found staffId={}, returning {} room(s)", staff.getId(), rooms.size());

        return rooms;
    }

    /**
     * Private helper method to delete staff with cleanup of room assignments and
     * user account.
     * Performs room reassignment within transaction, then attempts user-service
     * deletion asynchronously.
     */
    private UUID deleteStaffWithCleanup(Staff staff) {
        UUID staffId = staff.getId();
        UUID userId = staff.getUserId();

        log.info("Starting deletion of staff: {} (userId: {})", staffId, userId);

        List<BedStaff> assignedBeds = bedStaffRepository.findByStaff(staff);
        if (!assignedBeds.isEmpty()) {
            bedStaffRepository.deleteAllInBatch(assignedBeds);
        }

        List<Room> assignedRooms = roomRepository.findByAssignedStaff_Staff(staff);
        if (!assignedRooms.isEmpty()) {
            log.info("Removing staff {} from {} room(s)", staffId, assignedRooms.size());
            assignedRooms.forEach(room -> {
                room.getAssignedStaff().removeIf(rs -> rs.getStaff().getId().equals(staffId));
            });
            roomRepository.saveAll(assignedRooms);
        }

        repository.deleteById(staffId);
        log.info("Successfully deleted staff: {} and cleaned up room assignments", staffId);
        return userId;
    }

    @Override
    public void assignStaffToRoom(UUID staffId, UUID roomId) {
        Staff staff = repository.findById(staffId)
                .orElseThrow(() -> new ResourceNotFoundException("Staff not found"));
        Room room = roomRepository.findById(roomId)
                .orElseThrow(() -> new ResourceNotFoundException("Room not found"));

        List<Room> currentRooms = roomRepository.findByAssignedStaff_Staff(staff);
        List<Room> projectedRooms = new ArrayList<>(currentRooms);
        if (projectedRooms.stream().noneMatch(r -> r.getId().equals(room.getId()))) {
            projectedRooms.add(room);
        }

        StaffWorkloadValidationResponse validation = staffWorkloadService.evaluateProjectedLoad(staff, projectedRooms);
        if (validation.getStatus() == StaffWorkloadValidationResponse.ValidationStatus.BLOCKED) {
            throw new BadRequestException(validation.getMessage());
        }

        if (room.getAssignedStaff().stream().noneMatch(rs -> rs.getStaff().getId().equals(staff.getId()))) {
            room.getAssignedStaff().add(RoomStaff.builder()
                    .room(room)
                    .staff(staff)
                    .build());
            roomRepository.save(room);

            taskService.createSystemTask(
                    "Initial Room Assessment - Room #" + room.getRoomNumber(),
                    "Perform initial patient and room safety check for the newly assigned room.",
                    staff,
                    room.getId(),
                    null);
        }
    }

    @Override
    public List<Room> getRoomsNeedingStaff(com.medflow.hospitalservice.entity.enums.StaffRole role, Hospital hospital) {
        List<Room> allRooms = roomRepository.findByHospital(hospital);
        return allRooms.stream()
                .sorted(Comparator.comparingLong(room -> roomRepository.countStaffByRoomIdAndRole(room.getId(), role)))
                .collect(Collectors.toList());
    }

    @Override
    public void autoAssignStaff(Staff staff) {
        List<Room> currentRooms = roomRepository.findByAssignedStaff_Staff(staff);
        List<Room> candidateRooms = getRoomsNeedingStaff(staff.getRole(), staff.getHospital());

        Room bestRoom = null;
        int bestProjectedLoad = Integer.MAX_VALUE;

        for (Room candidateRoom : candidateRooms) {
            if (currentRooms.stream().anyMatch(room -> room.getId().equals(candidateRoom.getId()))) {
                continue;
            }

            List<Room> projectedRooms = new ArrayList<>(currentRooms);
            projectedRooms.add(candidateRoom);
            StaffWorkloadValidationResponse validation = staffWorkloadService.evaluateProjectedLoad(staff,
                    projectedRooms);

            if (validation.getStatus() == StaffWorkloadValidationResponse.ValidationStatus.BLOCKED) {
                continue;
            }

            if (validation.getProjectedLoad() < bestProjectedLoad) {
                bestProjectedLoad = validation.getProjectedLoad();
                bestRoom = candidateRoom;
            }
        }

        if (bestRoom != null) {
            assignStaffToRoom(staff.getId(), bestRoom.getId());
            log.info("Auto-assigned staff {} to room {}", staff.getId(), bestRoom.getRoomNumber());
            return;
        }

        log.warn("No workload-safe rooms found for auto-assigning staff {}", staff.getId());
    }

    private List<Room> resolveTargetRooms(List<UUID> uniqueRoomIds, Hospital hospital) {
        if (uniqueRoomIds.isEmpty()) {
            return List.of();
        }

        List<Room> targetRooms = roomRepository.findAllById(uniqueRoomIds);
        if (targetRooms.size() != uniqueRoomIds.size()) {
            throw new BadRequestException("One or more rooms were not found.");
        }

        for (Room room : targetRooms) {
            if (room.getHospital() == null || !room.getHospital().getId().equals(hospital.getId())) {
                throw new BadRequestException("One or more rooms do not belong to your hospital.");
            }
        }

        return targetRooms;
    }

    private int getCurrentLoad(Staff staff) {
        if (staff.getRole() == StaffRole.NURSE) {
            return staffWorkloadService.countPatientsForNurse(staff.getId());
        }
        if (staff.getRole() == StaffRole.DOCTOR) {
            return staffWorkloadService.countPatientsForDoctor(staff.getId());
        }
        return roomRepository.findByAssignedStaff_Staff(staff).size();
    }

    private String safeStaffName(Staff staff) {
        String first = staff.getFirstName() == null ? "" : staff.getFirstName().trim();
        String last = staff.getLastName() == null ? "" : staff.getLastName().trim();
        String full = (first + " " + last).trim();
        return full.isBlank() ? "Staff " + staff.getId() : full;
    }

    private void clearInitialRoomAssessmentTask(Staff staff, UUID roomId) {
        if (staff == null || roomId == null) {
            return;
        }

        taskRepository.deleteByAssignedStaffAndRoomIdAndOriginAndTitleStartingWith(
                staff,
                roomId,
                TaskOrigin.SYSTEM,
                INITIAL_ROOM_ASSESSMENT_TITLE_PREFIX);
    }

    /**
     * Attempt to delete user account from user-service.
     * Errors are logged but do NOT rollback staff deletion (asymmetric tolerance).
     */
    private void deleteUserAfterStaffCommit(UUID userId, String authorizationHeader) {
        if (userId == null) {
            log.warn("UserId is null, skipping user-service deletion");
            return;
        }

        try {
            log.info("Deleting user {} from user-service", userId);
            userProvisioningClient.deleteUser(authorizationHeader, userId);
            log.info("User {} deleted successfully", userId);
        } catch (RestClientException e) {
            log.error("Failed to delete user {}", userId, e);
        } catch (Exception e) {
            log.error("Failed to delete user {}", userId, e);
        }
    }
}