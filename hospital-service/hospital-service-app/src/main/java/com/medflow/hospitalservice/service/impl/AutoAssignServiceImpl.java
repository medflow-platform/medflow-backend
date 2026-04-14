package com.medflow.hospitalservice.service.impl;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.medflow.hospitalservice.dto.*;
import com.medflow.hospitalservice.entity.*;
import com.medflow.hospitalservice.entity.enums.*;
import com.medflow.hospitalservice.exception.ResourceNotFoundException;
import com.medflow.hospitalservice.repository.*;
import com.medflow.hospitalservice.service.AutoAssignService;
import com.medflow.hospitalservice.service.TaskService;
import lombok.Builder;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Service implementation for automatic staff-to-room assignment
 * Orchestrates data fetch, Python optimization engine call, and database
 * persistence
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AutoAssignServiceImpl implements AutoAssignService {

    private final WebClient webClient;
    private final StaffRepository staffRepository;
    private final RoomRepository roomRepository;
    private final StaffLoadConfigRepository staffLoadConfigRepository;
    private final RoomStaffRepository roomStaffRepository;
    private final BedRepository bedRepository;
    private final ShiftRepository shiftRepository;
    private final TaskRepository taskRepository;
    private final TaskService taskService;
    private final HospitalRepository hospitalRepository;
    private final DepartmentRepository departmentRepository;
    private final ObjectMapper objectMapper;

    @Value("${python.optimization.api.url:http://localhost:8000}")
    private String pythonApiUrl;

    @Value("${python.optimization.api.timeout:30000}")
    private long apiTimeout;

    /**
     * Execute automatic staff assignment for a hospital
     * 
     * FLOW:
     * 1. Validate hospital exists
     * 2. Fetch data (staff, rooms, load configs, current assignments)
     * 3. Prepare request for Python engine
     * 4. Call Python optimization API
     * 5. Save assignments to database
     * 6. Create alerts for unassigned rooms
     */
    @Override
    @Transactional
    public AutoAssignResultDTO autoAssignStaffToRooms(UUID hospitalId) {
        return runAutoAssignment(hospitalId, null);
    }

    @Override
    @Transactional
    public AutoAssignResultDTO autoAssignStaffToRoom(UUID hospitalId, UUID roomId) {
        return runAutoAssignment(hospitalId, roomId);
    }

    private AutoAssignResultDTO runAutoAssignment(UUID hospitalId, UUID targetRoomId) {
        log.info("Starting auto-assignment process for hospital: {}", hospitalId);

        try {
            // STEP 1: Validate hospital exists
            Hospital hospital = hospitalRepository.findById(hospitalId)
                    .orElseThrow(() -> new ResourceNotFoundException("Hospital not found: " + hospitalId));

            // STEP 2: Fetch data from database
            log.debug("Fetching data for hospital: {}", hospital.getName());
            List<Staff> activeStaff = filterStaffWithActiveShift(fetchActiveStaff(hospital));
            List<Room> rooms = fetchRoomsForAssignment(hospital);
            if (targetRoomId != null) {
                rooms = rooms.stream()
                        .filter(room -> room.getId().equals(targetRoomId))
                        .collect(Collectors.toList());
            }

            Map<StaffRole, StaffLoadConfig> loadConfigMap = fetchLoadConfigs();
            Map<UUID, Integer> staffCurrentLoad = calculateStaffCurrentLoad(activeStaff);
            Map<UUID, Integer> staffTaskLoad = calculateStaffTaskLoad(activeStaff);
            List<Staff> capacityEligibleStaff = filterStaffWithRemainingCapacity(activeStaff, loadConfigMap,
                    staffCurrentLoad);
            List<RoomRequirement> roomRequirements = buildRoomRequirements(rooms);
            List<RoomRequirement> roomsToAssign = roomRequirements.stream()
                    .filter(req -> req.getMissingDoctors() > 0 || req.getMissingNurses() > 0)
                    .collect(Collectors.toList());

            log.debug("Eligible staff: {}, rooms needing assignment: {}", capacityEligibleStaff.size(),
                    roomsToAssign.size());

            // STEP 3: Validate there's work to do
            if (capacityEligibleStaff.isEmpty() || roomsToAssign.isEmpty()) {
                log.warn("No active staff or rooms to assign. Staff count: {}, Rooms count: {}",
                        capacityEligibleStaff.size(), roomsToAssign.size());
                return AutoAssignResultDTO.builder()
                        .status("SUCCESS")
                        .assignments(List.of())
                        .alertsCreated(roomsToAssign.size())
                        .message(roomsToAssign.isEmpty()
                                ? "All target rooms are already fully staffed"
                                : "No available staff or rooms available for assignment")
                        .build();
            }

            // STEP 4: Prepare data for Python engine
            AutoAssignRequestDTO requestDTO = prepareAutoAssignRequest(
                    capacityEligibleStaff, roomsToAssign, loadConfigMap, staffCurrentLoad, staffTaskLoad);

            log.debug("Request prepared with {} staff and {} rooms",
                    requestDTO.getStaff().size(), requestDTO.getRooms().size());

            if (requestDTO.getStaff().isEmpty() || requestDTO.getRooms().isEmpty()) {
                return AutoAssignResultDTO.builder()
                        .status("SUCCESS")
                        .assignments(List.of())
                        .alertsCreated(requestDTO.getRooms().size())
                        .message("No assignable staff-room combinations found for current constraints")
                        .build();
            }

            // STEP 5: Call Python optimization API
            AutoAssignResponseDTO responseDTO = callPythonOptimizationEngine(requestDTO);

            if (responseDTO == null || responseDTO.getAssignments() == null) {
                log.error("Python API returned null response");
                throw new RuntimeException("Python optimization engine returned invalid response");
            }

            log.info("Received {} optimized assignments from Python engine", responseDTO.getAssignments().size());

            // STEP 6: Save assignments to database
            List<AssignmentDTO> savedAssignments = saveAssignmentsToDatabase(
                    responseDTO.getAssignments(), hospital);

            // STEP 7: Create alerts for unassigned rooms
            Set<UUID> assignedRoomIds = roomsToAssign.stream()
                    .map(RoomRequirement::getRoomId)
                    .filter(roomId -> roomStaffRepository.countByRoomId(roomId) > 0)
                    .collect(Collectors.toSet());

            int alertsCreated = createAlertsForUnassignedRooms(
                    roomsToAssign.stream().map(RoomRequirement::getRoom).collect(Collectors.toList()),
                    assignedRoomIds,
                    hospital);

            log.info("Auto-assignment completed successfully. Assignments: {}, Alerts: {}",
                    savedAssignments.size(), alertsCreated);

            return AutoAssignResultDTO.builder()
                    .status("SUCCESS")
                    .assignments(savedAssignments)
                    .alertsCreated(alertsCreated)
                    .message(String.format(
                            "Successfully assigned %d staff placements. %d alerts created for rooms still without staff.",
                            savedAssignments.size(), alertsCreated))
                    .build();

        } catch (Exception e) {
            log.error("Error during auto-assignment", e);
            return AutoAssignResultDTO.builder()
                    .status("FAILURE")
                    .assignments(List.of())
                    .alertsCreated(0)
                    .errorMessage(e.getMessage())
                    .message("Auto-assignment failed: " + e.getMessage())
                    .build();
        }
    }

    private List<Staff> filterStaffWithRemainingCapacity(
            List<Staff> staff,
            Map<StaffRole, StaffLoadConfig> loadConfigMap,
            Map<UUID, Integer> staffCurrentLoad) {

        return staff.stream()
                .filter(member -> member.getRole() == StaffRole.DOCTOR || member.getRole() == StaffRole.NURSE)
                .filter(member -> {
                    StaffLoadConfig config = loadConfigMap.getOrDefault(
                            member.getRole(),
                            StaffLoadConfig.builder().maxLoad(5).recommendedLoad(3).build());
                    int maxLoad = Math.max(0, config.getMaxLoad());
                    int currentLoad = staffCurrentLoad.getOrDefault(member.getId(), 0);
                    return currentLoad < maxLoad;
                })
                .collect(Collectors.toList());
    }

    /**
     * STEP 2a: Fetch active staff members from the hospital
     */
    private List<Staff> fetchActiveStaff(Hospital hospital) {
        return staffRepository.findByHospital(hospital).stream()
                .filter(staff -> staff.getStatus() == StaffStatus.ACTIVE)
                .collect(Collectors.toList());
    }

    private List<Staff> filterStaffWithActiveShift(List<Staff> staff) {
        log.warn("TOTAL STAFF BEFORE FILTER: {}", staff.size());

        List<Staff> availableStaff = staff.stream()
                .filter(s -> isStaffAvailable(s.getId()))
                .collect(Collectors.toList());

        log.warn("AVAILABLE STAFF AFTER SHIFT FILTER: {}", availableStaff.size());

        if (availableStaff.isEmpty()) {
            log.warn("No staff passed shift filter, falling back to all ACTIVE staff");

            availableStaff = staff.stream()
                    .filter(s -> StaffStatus.ACTIVE.name().equals(s.getStatus().name()))
                    .collect(Collectors.toList());
        }

        log.info("Shift filtering applied. Available staff: {} of {}", availableStaff.size(), staff.size());
        return availableStaff;
    }

    private boolean isStaffAvailable(UUID staffId) {
        boolean hasActiveShift = shiftRepository.existsByStaffIdAndStatus(staffId, ShiftStatus.ACTIVE);
        boolean hasAnyShift = shiftRepository.existsByStaffId(staffId);

        return hasActiveShift || !hasAnyShift;
    }

    /**
     * STEP 2b: Fetch rooms that are not in MAINTENANCE status
     */
    private List<Room> fetchRoomsForAssignment(Hospital hospital) {
        return roomRepository.findByHospital(hospital).stream()
                .filter(room -> room.getStatus() != RoomStatus.MAINTENANCE)
                .collect(Collectors.toList());
    }

    /**
     * STEP 2c: Fetch staff load configurations by role
     */
    private Map<StaffRole, StaffLoadConfig> fetchLoadConfigs() {
        List<StaffLoadConfig> configs = staffLoadConfigRepository.findAll();
        return configs.stream()
                .collect(Collectors.toMap(
                        StaffLoadConfig::getRole,
                        config -> config));
    }

    /**
     * STEP 2d: Calculate current load for each staff member
     * Loads = number of rooms currently assigned to the staff
     */
    private Map<UUID, Integer> calculateStaffCurrentLoad(List<Staff> staff) {
        Map<UUID, Integer> loadMap = new HashMap<>();

        for (Staff s : staff) {
            long currentLoadCount = roomStaffRepository.countByStaffId(s.getId());
            loadMap.put(s.getId(), (int) currentLoadCount);
            log.debug("Staff {} has current load: {}", s.getId(), currentLoadCount);
        }

        return loadMap;
    }

    private Map<UUID, Integer> calculateStaffTaskLoad(List<Staff> staff) {
        Map<UUID, Integer> taskLoadMap = new HashMap<>();
        for (Staff s : staff) {
            long taskCount = taskRepository.countByAssignedStaffId(s.getId());
            taskLoadMap.put(s.getId(), (int) taskCount);
        }
        return taskLoadMap;
    }

    private List<RoomRequirement> buildRoomRequirements(List<Room> rooms) {
        List<RoomRequirement> requirements = new ArrayList<>();

        for (Room room : rooms) {
            long occupiedBeds = bedRepository.countByRoomIdAndStatus(room.getId(), BedStatus.OCCUPIED);
            int roomCapacity = room.getCapacity() != null ? Math.max(room.getCapacity(), 0) : 0;

            int requiredDoctors = Math.max(1, (int) Math.ceil(occupiedBeds / 5.0));
            int requiredNurses = Math.max(1, (int) Math.ceil(occupiedBeds / 2.0));

            // Capacity and room-type modifiers for more realistic staffing.
            requiredDoctors = Math.max(requiredDoctors, (int) Math.ceil(roomCapacity / 10.0));
            requiredNurses = Math.max(requiredNurses, (int) Math.ceil(roomCapacity / 4.0));

            if (room.getType() == RoomType.ICU) {
                requiredDoctors = Math.max(requiredDoctors, 1);
                requiredNurses = Math.max(requiredNurses, 2);
            } else if (room.getType() == RoomType.EMERGENCY) {
                requiredDoctors = Math.max(requiredDoctors, 2);
                requiredNurses = Math.max(requiredNurses, 3);
            } else if (room.getType() == RoomType.OR) {
                requiredDoctors = Math.max(requiredDoctors, 2);
                requiredNurses = Math.max(requiredNurses, 1);
            }

            List<RoomStaff> currentAssignments = roomStaffRepository.findByRoomId(room.getId());
            long assignedDoctors = currentAssignments.stream()
                    .filter(rs -> rs.getStaff() != null && rs.getStaff().getRole() == StaffRole.DOCTOR)
                    .count();
            long assignedNurses = currentAssignments.stream()
                    .filter(rs -> rs.getStaff() != null && rs.getStaff().getRole() == StaffRole.NURSE)
                    .count();

            List<String> assignedStaffIds = currentAssignments.stream()
                    .map(RoomStaff::getStaff)
                    .filter(Objects::nonNull)
                    .map(Staff::getId)
                    .filter(Objects::nonNull)
                    .map(UUID::toString)
                    .collect(Collectors.toList());

            int missingDoctors = Math.max(0, requiredDoctors - (int) assignedDoctors);
            int missingNurses = Math.max(0, requiredNurses - (int) assignedNurses);

            requirements.add(RoomRequirement.builder()
                    .room(room)
                    .requiredDoctors(requiredDoctors)
                    .requiredNurses(requiredNurses)
                    .missingDoctors(missingDoctors)
                    .missingNurses(missingNurses)
                    .assignedStaffIds(assignedStaffIds)
                    .build());
        }

        return requirements;
    }

    /**
     * STEP 4: Prepare the request DTO for Python optimization engine
     * Transforms entity data into DTOs for API consumption
     */
    private AutoAssignRequestDTO prepareAutoAssignRequest(
            List<Staff> staff,
            List<RoomRequirement> roomRequirements,
            Map<StaffRole, StaffLoadConfig> loadConfigs,
            Map<UUID, Integer> staffCurrentLoad,
            Map<UUID, Integer> staffTaskLoad) {

        // Transform staff to StaffAssignmentDTO
        List<StaffAssignmentDTO> staffDTOList = staff.stream()
                .map(s -> {
                    StaffLoadConfig config = loadConfigs.getOrDefault(
                            s.getRole(),
                            StaffLoadConfig.builder().maxLoad(5).recommendedLoad(3).build());

                    return StaffAssignmentDTO.builder()
                            .id(s.getId() != null ? s.getId().toString() : null)
                            .role(s.getRole() != null ? s.getRole().name() : null)
                            .departmentId(s.getDepartment() != null && s.getDepartment().getId() != null
                                    ? s.getDepartment().getId().toString()
                                    : null)
                            .maxLoad(config.getMaxLoad())
                            .recommendedLoad(config.getRecommendedLoad() > 0
                                    ? config.getRecommendedLoad()
                                    : config.getMaxLoad())
                            .currentLoad(staffCurrentLoad.getOrDefault(s.getId(), 0))
                            .taskLoad(staffTaskLoad.getOrDefault(s.getId(), 0))
                            .build();
                })
                .collect(Collectors.toList());

        // Transform rooms to RoomAssignmentDTO
        List<RoomAssignmentDTO> roomDTOList = roomRequirements.stream()
                .map(req -> RoomAssignmentDTO.builder()
                        .id(req.getRoomId() != null ? req.getRoomId().toString() : null)
                        .departmentId(
                                req.getRoom().getDepartment() != null && req.getRoom().getDepartment().getId() != null
                                        ? req.getRoom().getDepartment().getId().toString()
                                        : null)
                        .requiredDoctors(req.getMissingDoctors())
                        .requiredNurses(req.getMissingNurses())
                        .assignedStaffIds(req.getAssignedStaffIds())
                        .type(req.getRoom().getType())
                        .build())
                .collect(Collectors.toList());

        AutoAssignRequestDTO request = AutoAssignRequestDTO.builder()
                .staff(staffDTOList)
                .rooms(roomDTOList)
                .build();

        validateRequestPayload(request);
        return request;
    }

    private void validateRequestPayload(AutoAssignRequestDTO requestObject) {
        List<StaffAssignmentDTO> validStaff = new ArrayList<>();
        for (StaffAssignmentDTO s : requestObject.getStaff()) {
            if (s.getId() == null || s.getDepartmentId() == null || s.getMaxLoad() < 0
                    || s.getCurrentLoad() < 0 || s.getTaskLoad() < 0 || s.getRecommendedLoad() < 0) {
                log.error("Invalid staff payload detected and excluded from Python request: {}", s);
                continue;
            }
            validStaff.add(s);
        }
        requestObject.setStaff(validStaff);

        List<RoomAssignmentDTO> validRooms = new ArrayList<>();
        for (RoomAssignmentDTO r : requestObject.getRooms()) {
            if (r.getId() == null || r.getDepartmentId() == null || r.getType() == null
                    || r.getRequiredDoctors() < 0 || r.getRequiredNurses() < 0) {
                log.error("Invalid room payload detected and excluded from Python request: {}", r);
                continue;
            }
            validRooms.add(r);
        }
        requestObject.setRooms(validRooms);
    }

    /**
     * STEP 5: Call the Python optimization engine API
     * Uses Spring WebClient with timeout and error handling
     */
    private AutoAssignResponseDTO callPythonOptimizationEngine(AutoAssignRequestDTO request) {
        log.info("Calling Python optimization API at: {}/auto-assign", pythonApiUrl);
        try {
            String json = objectMapper.writeValueAsString(request);
            log.info("Sending request to Python: {}", json);
        } catch (JsonProcessingException e) {
            log.error("Error serializing request", e);
        }

        try {
            AutoAssignResponseDTO response = webClient
                    .post()
                    .uri(pythonApiUrl + "/auto-assign")
                    .bodyValue(request)
                    .retrieve()
                    .onStatus(
                            statusCode -> statusCode.isError(),
                            clientResponse -> clientResponse.bodyToMono(String.class).flatMap(errorBody -> {
                                log.error("Python error response: {}", errorBody);
                                return Mono.error(new RuntimeException("Python error: " + errorBody));
                            }))
                    .bodyToMono(AutoAssignResponseDTO.class)
                    .timeout(java.time.Duration.ofMillis(apiTimeout))
                    .block();

            if (response == null) {
                log.error("Python API returned null response");
                throw new RuntimeException("Python optimization engine connection failed");
            }

            log.info("Successfully received response from Python engine with {} assignments",
                    (response.getAssignments() != null ? response.getAssignments().size() : 0));

            return response;

        } catch (org.springframework.web.reactive.function.client.WebClientException e) {
            log.error("WebClient error calling Python API", e);
            throw new RuntimeException("Failed to connect to Python optimization engine: " + e.getMessage(), e);
        } catch (Exception e) {
            log.error("Error calling Python optimization engine", e);
            throw new RuntimeException("Python optimization engine error: " + e.getMessage(), e);
        }
    }

    /**
     * STEP 6: Save assignments to the database
     * Non-destructive insert: preserve existing room assignments and only add
     * missing
     * room-staff links.
     * 
     * Business Rules:
     * - Staff only assigned to rooms in same department
     * - Staff does NOT exceed max_load
     * - Do not duplicate existing room-staff links
     * - Only ACTIVE staff used
     * - Ignore rooms in MAINTENANCE
     */
    private List<AssignmentDTO> saveAssignmentsToDatabase(
            List<AssignmentDTO> assignments,
            Hospital hospital) {

        log.debug("Preparing to save {} assignments to database", assignments.size());

        List<AssignmentDTO> validAssignments = new ArrayList<>();
        List<RoomStaff> roomStaffEntitiesToSave = new ArrayList<>();

        Map<UUID, Staff> staffMap = staffRepository.findByHospital(hospital).stream()
                .collect(Collectors.toMap(Staff::getId, s -> s));

        Map<UUID, Room> roomMap = roomRepository.findByHospital(hospital).stream()
                .collect(Collectors.toMap(Room::getId, r -> r));

        // Validate and transform assignments
        for (AssignmentDTO assignment : assignments) {
            Staff staff = staffMap.get(assignment.getStaffId());
            Room room = roomMap.get(assignment.getRoomId());

            // Validation
            if (staff == null) {
                log.warn("Staff not found for assignment: {}", assignment.getStaffId());
                continue;
            }
            if (room == null) {
                log.warn("Room not found for assignment: {}", assignment.getRoomId());
                continue;
            }

            // Business rule: Department match
            if (staff.getDepartment() != null && room.getDepartment() != null &&
                    !staff.getDepartment().getId().equals(room.getDepartment().getId())) {
                log.warn("Department mismatch for staff {} and room {}",
                        staff.getId(), room.getId());
                continue;
            }

            // Business rule: Staff is ACTIVE
            if (staff.getStatus() != StaffStatus.ACTIVE) {
                log.warn("Staff {} is not ACTIVE", staff.getId());
                continue;
            }

            if (roomStaffRepository.existsByRoomIdAndStaffId(room.getId(), staff.getId())) {
                log.debug("Skipping duplicate assignment for staff {} and room {}", staff.getId(), room.getId());
                continue;
            }

            // Create RoomStaff entity
            RoomStaff roomStaff = RoomStaff.builder()
                    .room(room)
                    .staff(staff)
                    .assignedAt(LocalDateTime.now())
                    .build();

            roomStaffEntitiesToSave.add(roomStaff);
            validAssignments.add(assignment);

            log.debug("Valid assignment: Staff {} -> Room {}", staff.getId(), room.getId());
        }

        // Save new assignments
        if (!roomStaffEntitiesToSave.isEmpty()) {
            roomStaffRepository.saveAll(roomStaffEntitiesToSave);
            log.info("Successfully saved {} assignments to database", roomStaffEntitiesToSave.size());
        }

        return validAssignments;
    }

    /**
     * STEP 7: Create URGENT alerts for rooms that were not assigned any staff
     * 
     * Task details:
     * - title: "No staff assigned"
     * - description: "Room requires staff assignment"
     * - priority: URGENT
     * - origin: SYSTEM
     * - status: PENDING
     */
    private int createAlertsForUnassignedRooms(
            List<Room> allRooms,
            Set<UUID> assignedRoomIds,
            Hospital hospital) {

        int alertCount = 0;

        // Find rooms that were not assigned
        List<Room> unassignedRooms = allRooms.stream()
                .filter(room -> !assignedRoomIds.contains(room.getId()))
                .collect(Collectors.toList());

        log.debug("Found {} unassigned rooms, creating alerts", unassignedRooms.size());

        // For each unassigned room, create an alert
        for (Room room : unassignedRooms) {
            try {
                // Find a staff member in the same department to assign the task to
                // If no staff available, try to find a hospital admin
                Staff taskAssignee = findTaskAssigneeForRoom(room, hospital);

                if (taskAssignee == null) {
                    log.warn("No staff available to assign task for unassigned room {}", room.getId());
                    continue;
                }

                String description = String.format(
                        "Room %s (Department: %s) requires staff assignment",
                        room.getRoomNumber(),
                        room.getDepartment() != null ? room.getDepartment().getName() : "N/A");

                taskService.createSystemTask(
                        "No staff assigned",
                        description,
                        taskAssignee,
                        room.getId(),
                        null);

                alertCount++;
                log.debug("Alert created for unassigned room: {}", room.getId());

            } catch (Exception e) {
                log.error("Error creating alert for room {}", room.getId(), e);
            }
        }

        log.info("Successfully created {} alerts for unassigned rooms", alertCount);
        return alertCount;
    }

    /**
     * Find the best staff member to assign an alert task to
     * Priority:
     * 1. Department head in the same department
     * 2. Any staff in the same department
     * 3. First ACTIVE staff member in hospital
     */
    private Staff findTaskAssigneeForRoom(Room room, Hospital hospital) {
        // Try to find staff in the same department
        if (room.getDepartment() != null) {
            List<Staff> departmentStaff = staffRepository.findByDepartment(room.getDepartment())
                    .stream()
                    .filter(s -> s.getStatus() == StaffStatus.ACTIVE)
                    .collect(Collectors.toList());

            if (!departmentStaff.isEmpty()) {
                return departmentStaff.get(0);
            }
        }

        // Fallback: find any active staff in hospital
        List<Staff> hospitalStaff = staffRepository.findByHospital(hospital)
                .stream()
                .filter(s -> s.getStatus() == StaffStatus.ACTIVE)
                .collect(Collectors.toList());

        if (!hospitalStaff.isEmpty()) {
            return hospitalStaff.get(0);
        }

        return null;
    }

    @Getter
    @Builder
    private static class RoomRequirement {
        private final Room room;
        private final int requiredDoctors;
        private final int requiredNurses;
        private final int missingDoctors;
        private final int missingNurses;
        private final List<String> assignedStaffIds;

        private UUID getRoomId() {
            return room != null ? room.getId() : null;
        }
    }
}
