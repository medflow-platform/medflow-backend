package com.medflow.hospitalservice.service;

import com.medflow.hospitalservice.dto.AssignmentExplanationAssignmentSummary;
import com.medflow.hospitalservice.dto.AssignmentExplanationEvaluation;
import com.medflow.hospitalservice.dto.AssignmentExplanationRecommendation;
import com.medflow.hospitalservice.dto.AssignmentExplanationReason;
import com.medflow.hospitalservice.dto.AssignmentExplanationResponse;
import com.medflow.hospitalservice.dto.AssignmentExplanationRisk;
import com.medflow.hospitalservice.dto.AssignmentExplanationStaffSummary;
import com.medflow.hospitalservice.dto.GlobalAssignmentAnalysisResponse;
import com.medflow.hospitalservice.dto.GlobalAssignmentConstraintCheck;
import com.medflow.hospitalservice.dto.GlobalAssignmentIssueItem;
import com.medflow.hospitalservice.dto.GlobalAssignmentIssues;
import com.medflow.hospitalservice.dto.GlobalAssignmentMetrics;
import com.medflow.hospitalservice.dto.GlobalAssignmentOverallEvaluation;
import com.medflow.hospitalservice.dto.GlobalAssignmentRecommendation;
import com.medflow.hospitalservice.dto.GlobalAssignmentScoreBreakdown;
import com.medflow.hospitalservice.dto.ExplainAssignmentAssignment;
import com.medflow.hospitalservice.dto.ExplainAssignmentConstraints;
import com.medflow.hospitalservice.dto.ExplainAssignmentIssues;
import com.medflow.hospitalservice.dto.ExplainAssignmentReason;
import com.medflow.hospitalservice.dto.ExplainAssignmentRequest;
import com.medflow.hospitalservice.dto.ExplainAssignmentResponse;
import com.medflow.hospitalservice.dto.ExplainAssignmentRoom;
import com.medflow.hospitalservice.dto.ExplainAssignmentStaff;
import com.medflow.hospitalservice.dto.ExplainAssignmentStats;
import com.medflow.hospitalservice.dto.ExplainAssignmentSummary;
import com.medflow.hospitalservice.entity.Hospital;
import com.medflow.hospitalservice.entity.Room;
import com.medflow.hospitalservice.entity.RoomStaff;
import com.medflow.hospitalservice.entity.Staff;
import com.medflow.hospitalservice.entity.StaffLoadConfig;
import com.medflow.hospitalservice.entity.enums.StaffRole;
import com.medflow.hospitalservice.entity.enums.StaffStatus;
import com.medflow.hospitalservice.exception.ResourceNotFoundException;
import com.medflow.hospitalservice.repository.HospitalRepository;
import com.medflow.hospitalservice.repository.RoomRepository;
import com.medflow.hospitalservice.repository.RoomStaffRepository;
import com.medflow.hospitalservice.repository.StaffLoadConfigRepository;
import com.medflow.hospitalservice.repository.StaffRepository;
import com.medflow.hospitalservice.repository.projection.GlobalAssignmentRowProjection;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Comparator;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class AssignmentExplanationService {

    private static final int DEFAULT_MAX_SCORE = 100;

    private final HospitalRepository hospitalRepository;
    private final StaffRepository staffRepository;
    private final RoomRepository roomRepository;
    private final RoomStaffRepository roomStaffRepository;
    private final StaffLoadConfigRepository staffLoadConfigRepository;

    public ExplainAssignmentResponse buildExplanation(ExplainAssignmentRequest request) {
        List<ExplainAssignmentAssignment> assignments = request.getAssignments() == null ? Collections.emptyList()
                : request.getAssignments();
        List<ExplainAssignmentStaff> staffList = request.getStaff() == null ? Collections.emptyList()
                : request.getStaff();
        List<ExplainAssignmentRoom> roomList = request.getRooms() == null ? Collections.emptyList()
                : request.getRooms();

        ExplainAssignmentConstraints constraints = request.getConstraints();

        Map<String, ExplainAssignmentStaff> staffById = staffList.stream()
                .filter(staff -> StringUtils.hasText(staff.getId()))
                .collect(Collectors.toMap(ExplainAssignmentStaff::getId, staff -> staff, (left, right) -> left,
                        LinkedHashMap::new));

        Map<String, ExplainAssignmentRoom> roomById = roomList.stream()
                .filter(room -> StringUtils.hasText(room.getId()))
                .collect(Collectors.toMap(ExplainAssignmentRoom::getId, room -> room, (left, right) -> left,
                        LinkedHashMap::new));

        Map<String, Integer> assignmentCountByStaff = new LinkedHashMap<>();
        Map<String, List<ExplainAssignmentStaff>> assignedStaffByRoom = new LinkedHashMap<>();

        for (ExplainAssignmentAssignment assignment : assignments) {
            if (assignment == null || !StringUtils.hasText(assignment.getStaffId())
                    || !StringUtils.hasText(assignment.getRoomId())) {
                continue;
            }

            ExplainAssignmentStaff staff = staffById.get(assignment.getStaffId());
            ExplainAssignmentRoom room = roomById.get(assignment.getRoomId());
            if (staff == null || room == null) {
                continue;
            }

            assignmentCountByStaff.merge(staff.getId(), 1, Integer::sum);
            assignedStaffByRoom.computeIfAbsent(room.getId(), key -> new ArrayList<>()).add(staff);
        }

        List<String> criticalIssues = new ArrayList<>();
        List<String> warningIssues = new ArrayList<>();
        List<String> infoIssues = new ArrayList<>();

        int overloadedStaffCount = detectStaffOverload(
                staffList,
                constraints,
                assignmentCountByStaff,
                warningIssues,
                criticalIssues);

        int roomsWithoutNurses = detectMissingNurses(
                roomList,
                constraints,
                assignedStaffByRoom,
                criticalIssues);

        detectRoomCapacityViolations(
                roomList,
                constraints,
                assignedStaffByRoom,
                criticalIssues);

        detectDepartmentMismatch(
                constraints,
                assignments,
                staffById,
                roomById,
                warningIssues);

        if (criticalIssues.isEmpty() && warningIssues.isEmpty()) {
            infoIssues.add("All evaluated constraints passed with current assignments.");
        }

        List<ExplainAssignmentReason> reasons = buildReasons(
                assignments.size(),
                roomList.size(),
                staffList.size(),
                overloadedStaffCount,
                roomsWithoutNurses,
                warningIssues.size(),
                criticalIssues.size());

        String status = resolveStatus(criticalIssues, warningIssues);

        ExplainAssignmentStats stats = ExplainAssignmentStats.builder()
                .overloadedStaffCount(overloadedStaffCount)
                .roomsWithoutNurses(roomsWithoutNurses)
                .checkedConstraints(List.of(
                        "Minimum nurses per room",
                        "Maximum doctors per room",
                        "Maximum nurses per room",
                        "Maximum assignments per staff",
                        "Department alignment"))
                .build();

        ExplainAssignmentSummary summary = ExplainAssignmentSummary.builder()
                .doctor(buildDoctorSummary(staffList, assignedStaffByRoom, constraints))
                .room(buildRoomSummary(roomList, assignments.size(), roomsWithoutNurses))
                .department(buildDepartmentSummary(constraints, warningIssues))
                .status(status)
                .messages(buildSummaryMessages(criticalIssues, warningIssues, infoIssues))
                .build();

        ExplainAssignmentIssues issues = ExplainAssignmentIssues.builder()
                .critical(criticalIssues)
                .warnings(warningIssues)
                .info(infoIssues)
                .build();

        return ExplainAssignmentResponse.builder()
                .summary(summary)
                .reasons(reasons)
                .issues(issues)
                .stats(stats)
                .build();
    }

    @Transactional(readOnly = true)
    public AssignmentExplanationResponse explainAssignmentForStaff(UUID hospitalId, UUID staffId) {
        Staff staff = staffRepository.findByIdAndHospitalId(staffId, hospitalId)
                .orElseThrow(() -> new ResourceNotFoundException("Staff not found: " + staffId));

        List<RoomStaff> assignments = roomStaffRepository.findByStaffId(staffId);
        assignments.sort((first, second) -> compareAssignmentOrder(second, first));

        Optional<Room> selectedRoom = assignments.stream()
                .map(RoomStaff::getRoom)
                .filter(Objects::nonNull)
                .findFirst();

        Room room = selectedRoom.orElse(null);
        StaffLoadConfig config = staffLoadConfigRepository.findByRole(staff.getRole())
                .orElseGet(() -> StaffLoadConfig.builder()
                        .role(staff.getRole())
                        .recommendedLoad(3)
                        .maxLoad(5)
                        .build());

        int currentLoad = assignments.size();
        int recommendedLoad = safeInt(config.getRecommendedLoad(), 3);
        int maxLoad = safeInt(config.getMaxLoad(), 5);

        List<Staff> sameRolePeers = staffRepository.findByHospitalId(hospitalId).stream()
                .filter(peer -> peer.getRole() == staff.getRole())
                .filter(peer -> peer.getStatus() == StaffStatus.ACTIVE)
                .filter(peer -> !peer.getId().equals(staffId))
                .collect(Collectors.toList());

        int selectedScore = scoreCandidate(staff, room, currentLoad, recommendedLoad, maxLoad);
        int bestPeerScore = sameRolePeers.stream()
                .mapToInt(peer -> scoreCandidate(peer, room, (int) roomStaffRepository.countByStaffId(peer.getId()),
                        recommendedLoad, maxLoad))
                .max()
                .orElse(Integer.MIN_VALUE);

        boolean isOptimal = selectedScore >= bestPeerScore;
        List<RoomStaff> roomStaffAssignments = room == null ? List.of()
                : roomStaffRepository.findByRoomId(room.getId());
        long nursesInRoom = roomStaffAssignments.stream()
                .map(RoomStaff::getStaff)
                .filter(Objects::nonNull)
                .filter(roomStaff -> roomStaff.getRole() == StaffRole.NURSE)
                .count();

        AssignmentExplanationResponse response = AssignmentExplanationResponse.builder()
                .staff(AssignmentExplanationStaffSummary.builder()
                        .id(staffId.toString())
                        .name(fullName(staff))
                        .role(staff.getRole() != null ? staff.getRole().name() : "UNKNOWN")
                        .build())
                .assignment(AssignmentExplanationAssignmentSummary.builder()
                        .room(room != null ? labelRoom(room) : "Unassigned")
                        .department(room != null && room.getDepartment() != null ? room.getDepartment().getName()
                                : "Unassigned")
                        .build())
                .evaluation(AssignmentExplanationEvaluation.builder()
                        .isOptimal(isOptimal)
                        .score(clampScore(selectedScore))
                        .build())
                .reasons(buildStaffReasons(staff, room, currentLoad, recommendedLoad, bestPeerScore, isOptimal))
                .risks(buildStaffRisks(staff, room, currentLoad, recommendedLoad, maxLoad, nursesInRoom, sameRolePeers))
                .recommendations(buildStaffRecommendations(staff, room, currentLoad, recommendedLoad, maxLoad,
                        nursesInRoom, isOptimal))
                .build();

        return response;
    }

    @Transactional(readOnly = true)
    public GlobalAssignmentAnalysisResponse analyzeGlobalAssignment(UUID hospitalId) {
        hospitalRepository.findById(hospitalId)
                .orElseThrow(() -> new ResourceNotFoundException("Hospital not found: " + hospitalId));

        List<Staff> allStaff = staffRepository.findByHospitalId(hospitalId);
        List<Room> allRooms = roomRepository.findByHospitalId(hospitalId);
        List<GlobalAssignmentRowProjection> rows = roomStaffRepository.findGlobalAssignmentRows(hospitalId);

        Map<UUID, Integer> assignmentCountByStaff = new LinkedHashMap<>();
        Map<UUID, Integer> roomAssignmentCount = new LinkedHashMap<>();
        Map<UUID, Long> nurseCountByRoom = new LinkedHashMap<>();
        Map<UUID, Long> doctorCountByRoom = new LinkedHashMap<>();
        Map<UUID, GlobalAssignmentRowProjection> roomFirstAssignment = new LinkedHashMap<>();
        Map<UUID, List<GlobalAssignmentRowProjection>> rowsByRoom = new LinkedHashMap<>();
        Map<UUID, List<GlobalAssignmentRowProjection>> rowsByStaff = new LinkedHashMap<>();

        for (GlobalAssignmentRowProjection row : rows) {
            if (row == null || row.getStaffId() == null || row.getRoomId() == null) {
                continue;
            }

            assignmentCountByStaff.merge(row.getStaffId(), 1, Integer::sum);
            roomAssignmentCount.merge(row.getRoomId(), 1, Integer::sum);
            roomFirstAssignment.putIfAbsent(row.getRoomId(), row);
            rowsByRoom.computeIfAbsent(row.getRoomId(), key -> new ArrayList<>()).add(row);
            rowsByStaff.computeIfAbsent(row.getStaffId(), key -> new ArrayList<>()).add(row);

            if (row.getStaffRole() == StaffRole.NURSE) {
                nurseCountByRoom.merge(row.getRoomId(), 1L, Long::sum);
            }
            if (row.getStaffRole() == StaffRole.DOCTOR) {
                doctorCountByRoom.merge(row.getRoomId(), 1L, Long::sum);
            }
        }

        Map<UUID, Long> roomStaffCounts = roomAssignmentCount.entrySet().stream()
                .collect(Collectors.toMap(Map.Entry::getKey, entry -> entry.getValue().longValue()));

        int totalStaff = allStaff.size();
        int totalRooms = allRooms.size();
        int assignedStaffCount = (int) allStaff.stream()
                .filter(staff -> assignmentCountByStaff.containsKey(staff.getId()))
                .count();
        int unassignedStaff = totalStaff - assignedStaffCount;

        List<GlobalAssignmentIssueItem> criticalIssues = new ArrayList<>();
        List<GlobalAssignmentIssueItem> warningIssues = new ArrayList<>();
        List<GlobalAssignmentIssueItem> infoIssues = new ArrayList<>();

        int overloadedStaff = 0;
        int underutilizedStaff = 0;

        for (Staff staff : allStaff) {
            int currentLoad = assignmentCountByStaff.getOrDefault(staff.getId(), 0);
            int recommendedLoad = recommendedLoadFor(staff.getRole());
            int maxLoad = maxLoadFor(staff.getRole());
            List<String> assignedRooms = roomNamesForStaff(rowsByStaff, staff.getId());

            if (currentLoad > recommendedLoad) {
                overloadedStaff++;
                warningIssues.add(buildIssueItem(
                        fullName(staff),
                        assignedRooms.isEmpty() ? "No room assigned" : String.join(", ", assignedRooms),
                        String.format(Locale.ROOT, "%s is overloaded", fullName(staff)),
                        String.format(Locale.ROOT, "%d assignments", currentLoad),
                        String.format(Locale.ROOT, "Recommended maximum: %d assignments", recommendedLoad),
                        assignedRooms));
            }

            if (currentLoad == 0 && staff.getStatus() == StaffStatus.ACTIVE
                    && (staff.getRole() == StaffRole.DOCTOR || staff.getRole() == StaffRole.NURSE)) {
                underutilizedStaff++;
                infoIssues.add(buildIssueItem(
                        fullName(staff),
                        "Hospital-wide",
                        String.format(Locale.ROOT, "%s is active but unassigned", fullName(staff)),
                        "0 assignments",
                        "At least 1 assignment",
                        List.of()));
            }

            if (currentLoad > maxLoad) {
                criticalIssues.add(buildIssueItem(
                        fullName(staff),
                        assignedRooms.isEmpty() ? "No room assigned" : String.join(", ", assignedRooms),
                        String.format(Locale.ROOT, "%s exceeds maximum workload", fullName(staff)),
                        String.format(Locale.ROOT, "%d assignments", currentLoad),
                        String.format(Locale.ROOT, "Maximum allowed: %d assignments", maxLoad),
                        assignedRooms));
            }
        }

        int roomsWithoutNurses = 0;
        int roomsWithTooManyDoctors = 0;
        int departmentMismatchCount = 0;
        int roomsWithTooManyAssignments = 0;

        for (Room room : allRooms) {
            long nurseCount = nurseCountByRoom.getOrDefault(room.getId(), 0L);
            long doctorCount = doctorCountByRoom.getOrDefault(room.getId(), 0L);
            long assignmentCount = roomStaffCounts.getOrDefault(room.getId(), 0L);
            List<GlobalAssignmentRowProjection> roomRows = rowsByRoom.getOrDefault(room.getId(), List.of());
            List<String> doctorNames = roomRows.stream()
                    .filter(row -> row.getStaffRole() == StaffRole.DOCTOR)
                    .map(GlobalAssignmentRowProjection::getStaffFirstName)
                    .filter(StringUtils::hasText)
                    .collect(Collectors.toList());
            List<String> nurseNames = roomRows.stream()
                    .filter(row -> row.getStaffRole() == StaffRole.NURSE)
                    .map(GlobalAssignmentRowProjection::getStaffFirstName)
                    .filter(StringUtils::hasText)
                    .collect(Collectors.toList());
            List<String> allStaffNames = roomRows.stream()
                    .map(row -> combineName(row.getStaffFirstName(), row.getStaffLastName()))
                    .filter(StringUtils::hasText)
                    .distinct()
                    .collect(Collectors.toList());

            if (nurseCount < 1) {
                roomsWithoutNurses++;
                criticalIssues.add(buildIssueItem(
                        "Nurse coverage",
                        roomLabel(room),
                        String.format(Locale.ROOT, "Room %s has no nurses", roomLabel(room)),
                        String.format(Locale.ROOT, "%d nurses", nurseCount),
                        "Minimum 1 nurse",
                        nurseNames));
            }

            if (doctorCount > 2) {
                roomsWithTooManyDoctors++;
                warningIssues.add(buildIssueItem(
                        "Doctor cap",
                        roomLabel(room),
                        String.format(Locale.ROOT, "Room %s exceeds doctor limit", roomLabel(room)),
                        String.format(Locale.ROOT, "%d doctors", doctorCount),
                        "Maximum 2 doctors",
                        doctorNames));
            }

            if (room.getCapacity() != null && assignmentCount > room.getCapacity()) {
                roomsWithTooManyAssignments++;
                criticalIssues.add(buildIssueItem(
                        "Capacity",
                        roomLabel(room),
                        String.format(Locale.ROOT, "Room %s exceeds capacity", roomLabel(room)),
                        String.format(Locale.ROOT, "%d assignments", assignmentCount),
                        String.format(Locale.ROOT, "Maximum %d assignments", room.getCapacity()),
                        allStaffNames));
            }

            GlobalAssignmentRowProjection sample = roomFirstAssignment.get(room.getId());
            if (sample != null && sample.getRoomDepartmentId() != null && sample.getStaffDepartmentId() != null
                    && !Objects.equals(sample.getRoomDepartmentId(), sample.getStaffDepartmentId())) {
                departmentMismatchCount++;
                warningIssues.add(buildIssueItem(
                        "Department fit",
                        roomLabel(room),
                        String.format(Locale.ROOT, "Room %s has staff from the wrong department", roomLabel(room)),
                        sample.getStaffDepartmentName() != null ? sample.getStaffDepartmentName()
                                : "Unknown department",
                        sample.getRoomDepartmentName() != null ? sample.getRoomDepartmentName() : "Unknown department",
                        allStaffNames));
            }
        }

        int coverageDeduction = roomsWithoutNurses * 12;
        int workloadDeduction = (overloadedStaff * 8) + (underutilizedStaff * 3)
                + (int) Math.round(calculateBalancePenalty(allStaff, assignmentCountByStaff));
        int capacityDeduction = (roomsWithTooManyAssignments * 10) + (roomsWithTooManyDoctors * 6);
        int departmentDeduction = departmentMismatchCount * 5;
        int totalDeductions = coverageDeduction + workloadDeduction + capacityDeduction + departmentDeduction;

        int score = clampScore(100 - totalDeductions);
        String status = score >= 90 ? "good" : score >= 70 ? "acceptable" : "critical";

        GlobalAssignmentScoreBreakdown scoreBreakdown = GlobalAssignmentScoreBreakdown.builder()
                .baseScore(100)
                .coverageDeduction(coverageDeduction)
                .workloadDeduction(workloadDeduction)
                .capacityDeduction(capacityDeduction)
                .departmentDeduction(departmentDeduction)
                .balanceDeduction(0)
                .totalDeductions(totalDeductions)
                .finalScore(score)
                .build();

        List<GlobalAssignmentConstraintCheck> constraintChecks = new ArrayList<>();
        for (Room room : allRooms) {
            long nurseCount = nurseCountByRoom.getOrDefault(room.getId(), 0L);
            long doctorCount = doctorCountByRoom.getOrDefault(room.getId(), 0L);
            long assignmentCount = roomStaffCounts.getOrDefault(room.getId(), 0L);
            List<GlobalAssignmentRowProjection> roomRows = rowsByRoom.getOrDefault(room.getId(), List.of());
            List<String> staffNames = roomRows.stream()
                    .map(row -> combineName(row.getStaffFirstName(), row.getStaffLastName()))
                    .filter(StringUtils::hasText)
                    .distinct()
                    .collect(Collectors.toList());

            constraintChecks.add(buildConstraintCheck(
                    "Minimum nurses per room",
                    nurseCount >= 1,
                    roomLabel(room),
                    String.format(Locale.ROOT, "%d nurses", nurseCount),
                    "Minimum 1 nurse",
                    staffNames,
                    nurseCount >= 1 ? "Coverage is satisfied." : "Add a nurse to the room."));

            constraintChecks.add(buildConstraintCheck(
                    "Max doctors per room",
                    doctorCount <= 2,
                    roomLabel(room),
                    String.format(Locale.ROOT, "%d doctors", doctorCount),
                    "Maximum 2 doctors",
                    roomRows.stream()
                            .filter(row -> row.getStaffRole() == StaffRole.DOCTOR)
                            .map(row -> combineName(row.getStaffFirstName(), row.getStaffLastName()))
                            .filter(StringUtils::hasText)
                            .collect(Collectors.toList()),
                    doctorCount <= 2 ? "Doctor count is within the limit."
                            : "Reduce the number of doctors in the room."));

            if (room.getCapacity() != null) {
                constraintChecks.add(buildConstraintCheck(
                        "Room capacity",
                        assignmentCount <= room.getCapacity(),
                        roomLabel(room),
                        String.format(Locale.ROOT, "%d assignments", assignmentCount),
                        String.format(Locale.ROOT, "Maximum %d assignments", room.getCapacity()),
                        staffNames,
                        assignmentCount <= room.getCapacity() ? "Capacity is respected."
                                : "Move one or more assignments out of the room."));
            }

            GlobalAssignmentRowProjection sample = roomFirstAssignment.get(room.getId());
            if (sample != null && sample.getRoomDepartmentId() != null && sample.getStaffDepartmentId() != null) {
                constraintChecks.add(buildConstraintCheck(
                        "Department matching",
                        Objects.equals(sample.getRoomDepartmentId(), sample.getStaffDepartmentId()),
                        roomLabel(room),
                        sample.getStaffDepartmentName() != null ? sample.getStaffDepartmentName()
                                : "Unknown department",
                        sample.getRoomDepartmentName() != null ? sample.getRoomDepartmentName() : "Unknown department",
                        staffNames,
                        Objects.equals(sample.getRoomDepartmentId(), sample.getStaffDepartmentId())
                                ? "Assignments align with the room department."
                                : "Move the assignment to a same-department staff member."));
            }
        }

        constraintChecks.add(buildConstraintCheck(
                "Workload balance",
                overloadedStaff == 0,
                "Hospital-wide",
                String.format(Locale.ROOT, "%d overloaded staff", overloadedStaff),
                "0 overloaded staff",
                allStaff.stream()
                        .filter(staff -> assignmentCountByStaff.getOrDefault(staff.getId(),
                                0) > recommendedLoadFor(staff.getRole()))
                        .map(this::fullName)
                        .collect(Collectors.toList()),
                overloadedStaff == 0 ? "Workload is balanced." : "Reassign work away from overloaded staff."));

        List<GlobalAssignmentRecommendation> recommendations = new ArrayList<>();
        addCoverageRecommendations(recommendations, allRooms, allStaff, rowsByRoom, rowsByStaff, roomAssignmentCount,
                assignmentCountByStaff);
        addWorkloadRecommendations(recommendations, allStaff, allRooms, rowsByStaff, assignmentCountByStaff,
                roomAssignmentCount);
        addDepartmentRecommendations(recommendations, allRooms, roomFirstAssignment, rowsByRoom, rowsByStaff);
        addCapacityRecommendations(recommendations, allRooms, roomAssignmentCount, rowsByRoom);

        if (recommendations.isEmpty()) {
            recommendations.add(GlobalAssignmentRecommendation.builder()
                    .action("Keep the current assignment plan")
                    .target("Hospital-wide")
                    .reason("No constraint violations were detected.")
                    .priority("low")
                    .expectedImpact("Maintains the current healthy assignment state.")
                    .actionType("NO_OP")
                    .build());
        }

        GlobalAssignmentIssues issues = GlobalAssignmentIssues.builder()
                .critical(criticalIssues)
                .warnings(warningIssues)
                .info(infoIssues.isEmpty()
                        ? List.of(buildIssueItem("Info", "Hospital-wide", "No informational issues detected.",
                                "0 open info issues", "No action needed", List.of()))
                        : infoIssues)
                .build();

        GlobalAssignmentMetrics metrics = GlobalAssignmentMetrics.builder()
                .totalStaff(totalStaff)
                .totalRooms(totalRooms)
                .assignedStaff(assignedStaffCount)
                .unassignedStaff(unassignedStaff)
                .roomsWithoutNurses(roomsWithoutNurses)
                .overloadedStaff(overloadedStaff)
                .build();

        GlobalAssignmentOverallEvaluation overallEvaluation = GlobalAssignmentOverallEvaluation.builder()
                .status(status)
                .score(score)
                .summary(buildGlobalSummary(score, roomsWithoutNurses, overloadedStaff, departmentMismatchCount,
                        underutilizedStaff))
                .build();

        return GlobalAssignmentAnalysisResponse.builder()
                .overallEvaluation(overallEvaluation)
                .metrics(metrics)
                .scoreBreakdown(scoreBreakdown)
                .constraintChecks(constraintChecks)
                .issues(issues)
                .recommendations(recommendations)
                .build();
    }

    private GlobalAssignmentConstraintCheck buildConstraintCheck(String name, boolean passed, String room,
            String currentValue,
            String allowedValue, List<String> staffNames, String details) {
        return GlobalAssignmentConstraintCheck.builder()
                .name(name)
                .status(passed ? "passed" : "failed")
                .room(room)
                .currentValue(currentValue)
                .allowedValue(allowedValue)
                .staffNames(staffNames)
                .details(details)
                .build();
    }

    private String buildGlobalSummary(
            int score,
            int roomsWithoutNurses,
            int overloadedStaff,
            int departmentMismatchCount,
            int underutilizedStaff) {
        if (score >= 90) {
            return String.format(Locale.ROOT,
                    "Overall assignment health is good. Coverage is stable and constraints are largely respected.");
        }
        if (score >= 70) {
            return String.format(Locale.ROOT,
                    "Overall assignment health is acceptable, but %d overloaded staff member(s), %d uncovered room(s), and %d department mismatch(es) require review.",
                    overloadedStaff, roomsWithoutNurses, departmentMismatchCount);
        }
        return String.format(Locale.ROOT,
                "Overall assignment health is critical. %d room(s) lack nurse coverage, %d staff member(s) are overloaded, and %d staff member(s) are underutilized.",
                roomsWithoutNurses, overloadedStaff, underutilizedStaff);
    }

    private double calculateBalancePenalty(List<Staff> allStaff, Map<UUID, Integer> assignmentCountByStaff) {
        List<Integer> loads = allStaff.stream()
                .filter(staff -> staff.getRole() == StaffRole.DOCTOR || staff.getRole() == StaffRole.NURSE)
                .map(staff -> assignmentCountByStaff.getOrDefault(staff.getId(), 0))
                .collect(Collectors.toList());

        if (loads.isEmpty()) {
            return 0;
        }

        int max = loads.stream().mapToInt(Integer::intValue).max().orElse(0);
        int min = loads.stream().mapToInt(Integer::intValue).min().orElse(0);
        double average = loads.stream().mapToInt(Integer::intValue).average().orElse(0);
        double spreadPenalty = Math.max(0, max - min) * 2.0;
        double skewPenalty = average == 0 ? 0 : Math.min(10.0, Math.abs(max - average) * 1.5);
        return Math.min(25.0, spreadPenalty + skewPenalty);
    }

    private int recommendedLoadFor(StaffRole role) {
        return staffLoadConfigRepository.findByRole(role)
                .map(StaffLoadConfig::getRecommendedLoad)
                .filter(Objects::nonNull)
                .orElseGet(() -> role == StaffRole.DOCTOR ? 10 : role == StaffRole.NURSE ? 5 : 3);
    }

    private int maxLoadFor(StaffRole role) {
        return staffLoadConfigRepository.findByRole(role)
                .map(StaffLoadConfig::getMaxLoad)
                .filter(Objects::nonNull)
                .orElseGet(() -> role == StaffRole.DOCTOR ? 15 : role == StaffRole.NURSE ? 8 : 5);
    }

    private List<AssignmentExplanationReason> buildStaffReasons(
            Staff staff,
            Room room,
            int currentLoad,
            int recommendedLoad,
            int bestPeerScore,
            boolean isOptimal) {
        List<AssignmentExplanationReason> reasons = new ArrayList<>();

        reasons.add(AssignmentExplanationReason.builder()
                .title("Workload fit")
                .description(String.format(
                        Locale.ROOT,
                        "%s currently carries %d room assignment(s), against a recommended load of %d.",
                        fullName(staff),
                        currentLoad,
                        recommendedLoad))
                .build());

        reasons.add(AssignmentExplanationReason.builder()
                .title("Role and department match")
                .description(room != null && staff.getDepartment() != null && room.getDepartment() != null
                        && Objects.equals(staff.getDepartment().getId(), room.getDepartment().getId())
                                ? String.format(Locale.ROOT, "%s matches Room %s in the same department.",
                                        fullName(staff), labelRoom(room))
                                : String.format(Locale.ROOT,
                                        "%s is covering Room %s with a cross-department assignment.", fullName(staff),
                                        labelRoom(room)))
                .build());

        reasons.add(AssignmentExplanationReason.builder()
                .title("Alternative comparison")
                .description(isOptimal
                        ? String.format(Locale.ROOT,
                                "No same-role peer scored higher for this room. Best alternative score: %d.",
                                bestPeerScore == Integer.MIN_VALUE ? 0 : bestPeerScore)
                        : String.format(Locale.ROOT,
                                "At least one same-role peer scored higher for this room. Best alternative score: %d.",
                                bestPeerScore))
                .build());

        return reasons;
    }

    private List<AssignmentExplanationRisk> buildStaffRisks(
            Staff staff,
            Room room,
            int currentLoad,
            int recommendedLoad,
            int maxLoad,
            long nursesInRoom,
            List<Staff> sameRolePeers) {
        List<AssignmentExplanationRisk> risks = new ArrayList<>();

        if (currentLoad > maxLoad) {
            risks.add(AssignmentExplanationRisk.builder()
                    .level("high")
                    .message(
                            String.format(Locale.ROOT, "%s is above the maximum room load threshold.", fullName(staff)))
                    .impact("Immediate overload risk and reduced response quality.")
                    .build());
        } else if (currentLoad > recommendedLoad) {
            risks.add(AssignmentExplanationRisk.builder()
                    .level("medium")
                    .message(String.format(Locale.ROOT, "%s is above the recommended load threshold.", fullName(staff)))
                    .impact("Higher handoff pressure and less buffer for urgent changes.")
                    .build());
        }

        if (room != null && room.getDepartment() != null && staff.getDepartment() != null
                && !Objects.equals(room.getDepartment().getId(), staff.getDepartment().getId())) {
            risks.add(AssignmentExplanationRisk.builder()
                    .level("medium")
                    .message(String.format(Locale.ROOT, "%s is assigned outside the room department.", fullName(staff)))
                    .impact("Department misalignment can slow escalation and reduce continuity.")
                    .build());
        }

        if (room != null && nursesInRoom < 1) {
            risks.add(AssignmentExplanationRisk.builder()
                    .level("high")
                    .message(String.format(Locale.ROOT, "Room %s has no nurse coverage.", labelRoom(room)))
                    .impact("The room remains under-covered and requires at least one nurse.")
                    .build());
        }

        if (!sameRolePeers.isEmpty()) {
            int minPeerLoad = sameRolePeers.stream()
                    .mapToInt(peer -> (int) roomStaffRepository.countByStaffId(peer.getId()))
                    .min()
                    .orElse(currentLoad);
            if (currentLoad - minPeerLoad >= 2) {
                risks.add(AssignmentExplanationRisk.builder()
                        .level("low")
                        .message("Other same-role staff have lower load.")
                        .impact("This assignment may reduce balancing across the team.")
                        .build());
            }
        }

        return risks;
    }

    private List<AssignmentExplanationRecommendation> buildStaffRecommendations(
            Staff staff,
            Room room,
            int currentLoad,
            int recommendedLoad,
            int maxLoad,
            long nursesInRoom,
            boolean isOptimal) {
        List<AssignmentExplanationRecommendation> recommendations = new ArrayList<>();

        if (currentLoad > maxLoad) {
            recommendations.add(AssignmentExplanationRecommendation.builder()
                    .action("Reassign one room from this staff member")
                    .benefit("Brings workload back under the maximum threshold.")
                    .build());
        } else if (currentLoad > recommendedLoad) {
            recommendations.add(AssignmentExplanationRecommendation.builder()
                    .action("Move one room to a lower-load peer")
                    .benefit("Reduces overload risk while preserving coverage.")
                    .build());
        }

        if (room != null && staff.getDepartment() != null && room.getDepartment() != null
                && !Objects.equals(room.getDepartment().getId(), staff.getDepartment().getId())) {
            recommendations.add(AssignmentExplanationRecommendation.builder()
                    .action("Swap with a staff member from the same department")
                    .benefit("Improves operational alignment and reduces coordination friction.")
                    .build());
        }

        if (room != null && nursesInRoom < 1) {
            recommendations.add(AssignmentExplanationRecommendation.builder()
                    .action("Add an additional nurse to the room")
                    .benefit("Restores minimum coverage and improves bedside continuity.")
                    .build());
        }

        if (isOptimal) {
            recommendations.add(AssignmentExplanationRecommendation.builder()
                    .action("Keep the current assignment")
                    .benefit("Current staffing is the best available fit under the evaluated constraints.")
                    .build());
        }

        return recommendations;
    }

    private int scoreCandidate(Staff staff, Room room, int currentLoad, int recommendedLoad, int maxLoad) {
        int score = 0;

        if (room != null && staff.getDepartment() != null && room.getDepartment() != null
                && Objects.equals(staff.getDepartment().getId(), room.getDepartment().getId())) {
            score += 35;
        } else {
            score += 10;
        }

        if (staff.getStatus() == StaffStatus.ACTIVE) {
            score += 20;
        }

        if (currentLoad <= recommendedLoad) {
            score += 30;
        } else if (currentLoad <= maxLoad) {
            score += 15;
        } else {
            score += 0;
        }

        if (room != null && staff.getDepartment() != null && room.getDepartment() != null
                && Objects.equals(staff.getDepartment().getId(), room.getDepartment().getId())) {
            score += 15;
        }

        return clampScore(score);
    }

    private int compareAssignmentOrder(RoomStaff first, RoomStaff second) {
        if (first == null || second == null) {
            return 0;
        }
        if (first.getAssignedAt() == null && second.getAssignedAt() == null) {
            return 0;
        }
        if (first.getAssignedAt() == null) {
            return -1;
        }
        if (second.getAssignedAt() == null) {
            return 1;
        }
        return first.getAssignedAt().compareTo(second.getAssignedAt());
    }

    private int safeInt(Integer value, int fallback) {
        return value == null ? fallback : value;
    }

    private int clampScore(int value) {
        return Math.max(0, Math.min(DEFAULT_MAX_SCORE, value));
    }

    private String fullName(Staff staff) {
        String firstName = staff.getFirstName() == null ? "" : staff.getFirstName().trim();
        String lastName = staff.getLastName() == null ? "" : staff.getLastName().trim();
        String name = (firstName + " " + lastName).trim();
        return StringUtils.hasText(name) ? name : "Unknown staff";
    }

    private String labelRoom(Room room) {
        return StringUtils.hasText(room.getRoomNumber()) ? room.getRoomNumber() : room.getId().toString();
    }

    private String roomLabel(Room room) {
        return labelRoom(room);
    }

    private GlobalAssignmentIssueItem buildIssueItem(String who, String where, String what, String currentValue,
            String expectedValue, List<String> staffNames) {
        return GlobalAssignmentIssueItem.builder()
                .who(who)
                .where(where)
                .what(what)
                .currentValue(currentValue)
                .expectedValue(expectedValue)
                .staffNames(staffNames)
                .build();
    }

    private String combineName(String firstName, String lastName) {
        String combined = ((firstName == null ? "" : firstName.trim()) + " "
                + (lastName == null ? "" : lastName.trim())).trim();
        return StringUtils.hasText(combined) ? combined : "Unknown staff";
    }

    private List<String> roomNamesForStaff(Map<UUID, List<GlobalAssignmentRowProjection>> rowsByStaff, UUID staffId) {
        return rowsByStaff.getOrDefault(staffId, List.of()).stream()
                .map(row -> labelRoomFromProjection(row))
                .filter(StringUtils::hasText)
                .distinct()
                .collect(Collectors.toList());
    }

    private String labelRoomFromProjection(GlobalAssignmentRowProjection row) {
        if (row == null) {
            return "Unknown room";
        }
        return StringUtils.hasText(row.getRoomNumber()) ? row.getRoomNumber() : row.getRoomId().toString();
    }

    private void addCoverageRecommendations(
            List<GlobalAssignmentRecommendation> recommendations,
            List<Room> allRooms,
            List<Staff> allStaff,
            Map<UUID, List<GlobalAssignmentRowProjection>> rowsByRoom,
            Map<UUID, List<GlobalAssignmentRowProjection>> rowsByStaff,
            Map<UUID, Integer> roomAssignmentCount,
            Map<UUID, Integer> assignmentCountByStaff) {
        List<Room> uncoveredRooms = allRooms.stream()
                .filter(room -> rowsByRoom.getOrDefault(room.getId(), List.of()).stream()
                        .noneMatch(row -> row.getStaffRole() == StaffRole.NURSE))
                .collect(Collectors.toList());

        for (Room uncoveredRoom : uncoveredRooms) {
            Optional<Staff> donor = findBestNurseDonor(allStaff, assignmentCountByStaff);
            if (donor.isEmpty()) {
                continue;
            }
            String donorName = donor.map(this::fullName).orElse("Unknown staff");
            String donorRoom = roomNamesForStaff(rowsByStaff, donor.get().getId()).stream().findFirst()
                    .orElse("Unassigned");
            recommendations.add(GlobalAssignmentRecommendation.builder()
                    .action(String.format(Locale.ROOT, "Move Nurse '%s' to Room %s", donorName,
                            roomLabel(uncoveredRoom)))
                    .target(String.format(Locale.ROOT, "%s -> %s", donorRoom, roomLabel(uncoveredRoom)))
                    .reason(String.format(Locale.ROOT, "Room %s has 0 nurses assigned.", roomLabel(uncoveredRoom)))
                    .priority("high")
                    .expectedImpact("Closes a patient-safety coverage gap.")
                    .actionType("REASSIGN")
                    .staffId(donor.get().getId().toString())
                    .fromRoomId(null)
                    .toRoomId(uncoveredRoom.getId().toString())
                    .staffName(donorName)
                    .fromRoomName(donorRoom)
                    .toRoomName(roomLabel(uncoveredRoom))
                    .build());
            break;
        }
    }

    private Optional<Staff> findBestNurseDonor(
            List<Staff> allStaff,
            Map<UUID, Integer> assignmentCountByStaff) {
        return allStaff.stream()
                .filter(staff -> staff.getRole() == StaffRole.NURSE)
                .filter(staff -> assignmentCountByStaff.getOrDefault(staff.getId(), 0) > 1)
                .min(Comparator.comparingInt(staff -> assignmentCountByStaff.getOrDefault(staff.getId(), 0)));
    }

    private void addWorkloadRecommendations(
            List<GlobalAssignmentRecommendation> recommendations,
            List<Staff> allStaff,
            List<Room> allRooms,
            Map<UUID, List<GlobalAssignmentRowProjection>> rowsByStaff,
            Map<UUID, Integer> assignmentCountByStaff,
            Map<UUID, Integer> roomAssignmentCount) {
        Optional<Staff> overloadedStaff = allStaff.stream()
                .filter(staff -> assignmentCountByStaff.getOrDefault(staff.getId(),
                        0) > recommendedLoadFor(staff.getRole()))
                .max(Comparator.comparingInt(staff -> assignmentCountByStaff.getOrDefault(staff.getId(), 0)));

        if (overloadedStaff.isEmpty()) {
            return;
        }

        Staff sourceStaff = overloadedStaff.get();
        List<String> sourceRooms = roomNamesForStaff(rowsByStaff, sourceStaff.getId());
        Optional<Staff> targetStaff = allStaff.stream()
                .filter(staff -> staff.getStatus() == StaffStatus.ACTIVE)
                .filter(staff -> staff.getRole() == sourceStaff.getRole())
                .filter(staff -> assignmentCountByStaff.getOrDefault(staff.getId(),
                        0) < recommendedLoadFor(staff.getRole()))
                .min(Comparator.comparingInt(staff -> assignmentCountByStaff.getOrDefault(staff.getId(), 0)));

        String sourceRoom = sourceRooms.stream().findFirst().orElse("Unassigned");
        String targetRoom = allRooms.stream()
                .filter(room -> roomAssignmentCount.getOrDefault(room.getId(), 0) < safeInt(room.getCapacity(),
                        Integer.MAX_VALUE))
                .map(this::roomLabel)
                .findFirst()
                .orElse("Unassigned room");

        String targetStaffName = targetStaff.map(this::fullName).orElse("available staff");
        recommendations.add(GlobalAssignmentRecommendation.builder()
                .action(String.format(Locale.ROOT, "Move one assignment off %s", fullName(sourceStaff)))
                .target(String.format(Locale.ROOT, "%s -> %s", sourceRoom, targetRoom))
                .reason(String.format(Locale.ROOT, "%s is above the recommended workload.", fullName(sourceStaff)))
                .priority("medium")
                .expectedImpact(String.format(Locale.ROOT, "Reduces overload on %s and improves balance for %s.",
                        fullName(sourceStaff), targetStaffName))
                .actionType("REASSIGN")
                .staffId(sourceStaff.getId().toString())
                .fromRoomId(sourceRooms.isEmpty() ? null
                        : rowsByStaff.get(sourceStaff.getId()).get(0).getRoomId().toString())
                .toRoomId(allRooms.stream().filter(room -> roomLabel(room).equals(targetRoom))
                        .map(room -> room.getId().toString()).findFirst().orElse(null))
                .staffName(fullName(sourceStaff))
                .fromRoomName(sourceRoom)
                .toRoomName(targetRoom)
                .build());
    }

    private void addDepartmentRecommendations(
            List<GlobalAssignmentRecommendation> recommendations,
            List<Room> allRooms,
            Map<UUID, GlobalAssignmentRowProjection> roomFirstAssignment,
            Map<UUID, List<GlobalAssignmentRowProjection>> rowsByRoom,
            Map<UUID, List<GlobalAssignmentRowProjection>> rowsByStaff) {
        for (Room room : allRooms) {
            GlobalAssignmentRowProjection sample = roomFirstAssignment.get(room.getId());
            if (sample == null || sample.getRoomDepartmentId() == null || sample.getStaffDepartmentId() == null) {
                continue;
            }
            if (Objects.equals(sample.getRoomDepartmentId(), sample.getStaffDepartmentId())) {
                continue;
            }

            String staffName = rowsByRoom.getOrDefault(room.getId(), List.of()).stream()
                    .filter(row -> !Objects.equals(row.getRoomDepartmentId(), row.getStaffDepartmentId()))
                    .map(row -> combineName(row.getStaffFirstName(), row.getStaffLastName()))
                    .findFirst()
                    .orElse("staff member");

            recommendations.add(GlobalAssignmentRecommendation.builder()
                    .action(String.format(Locale.ROOT, "Move %s to a %s room", staffName,
                            sample.getRoomDepartmentName()))
                    .target(String.format(Locale.ROOT, "%s -> %s", roomLabel(room), sample.getRoomDepartmentName()))
                    .reason(String.format(Locale.ROOT, "Room %s expects staff from %s.", roomLabel(room),
                            sample.getRoomDepartmentName()))
                    .priority("medium")
                    .expectedImpact("Aligns staff with the correct department.")
                    .actionType("REASSIGN")
                    .staffName(staffName)
                    .fromRoomName(roomLabel(room))
                    .toRoomName(sample.getRoomDepartmentName())
                    .build());
            break;
        }
    }

    private void addCapacityRecommendations(
            List<GlobalAssignmentRecommendation> recommendations,
            List<Room> allRooms,
            Map<UUID, Integer> roomAssignmentCount,
            Map<UUID, List<GlobalAssignmentRowProjection>> rowsByRoom) {
        for (Room room : allRooms) {
            long assignedCount = roomAssignmentCount.getOrDefault(room.getId(), 0);
            if (room.getCapacity() == null || assignedCount <= room.getCapacity()) {
                continue;
            }

            List<String> staffNames = rowsByRoom.getOrDefault(room.getId(), List.of()).stream()
                    .map(row -> combineName(row.getStaffFirstName(), row.getStaffLastName()))
                    .distinct()
                    .collect(Collectors.toList());

            recommendations.add(GlobalAssignmentRecommendation.builder()
                    .action(String.format(Locale.ROOT, "Reduce assignments in Room %s", roomLabel(room)))
                    .target(roomLabel(room))
                    .reason(String.format(Locale.ROOT, "Room %s has %d assignments and a capacity of %d.",
                            roomLabel(room), assignedCount, room.getCapacity()))
                    .priority("high")
                    .expectedImpact("Restores room capacity compliance.")
                    .actionType("REASSIGN")
                    .toRoomName(roomLabel(room))
                    .build());
            break;
        }
    }

    private int detectStaffOverload(
            List<ExplainAssignmentStaff> staffList,
            ExplainAssignmentConstraints constraints,
            Map<String, Integer> assignmentCountByStaff,
            List<String> warningIssues,
            List<String> criticalIssues) {
        int overloaded = 0;

        for (ExplainAssignmentStaff staff : staffList) {
            if (staff == null || !StringUtils.hasText(staff.getId())) {
                continue;
            }

            int recommendedLoad = positiveOrDefault(staff.getRecommendedLoad(),
                    constraints.getMaxAssignmentsPerStaff());
            int currentLoad = positiveOrDefault(staff.getCurrentLoad(),
                    assignmentCountByStaff.getOrDefault(staff.getId(), 0));
            int configuredMax = positiveOrDefault(constraints.getMaxAssignmentsPerStaff(), recommendedLoad);

            if (currentLoad > recommendedLoad) {
                overloaded++;
                String baseMessage = String.format(
                        Locale.ROOT,
                        "%s handles %d assignments with a recommended maximum of %d. Reassign at least %d assignment(s).",
                        staffLabel(staff),
                        currentLoad,
                        recommendedLoad,
                        currentLoad - recommendedLoad);

                if (currentLoad > configuredMax) {
                    criticalIssues.add(baseMessage);
                } else {
                    warningIssues.add(baseMessage);
                }
            }
        }

        return overloaded;
    }

    private int detectMissingNurses(
            List<ExplainAssignmentRoom> rooms,
            ExplainAssignmentConstraints constraints,
            Map<String, List<ExplainAssignmentStaff>> assignedStaffByRoom,
            List<String> criticalIssues) {
        int roomsWithoutNurses = 0;
        int minNursePerRoom = positiveOrDefault(constraints.getMinNursePerRoom(), 0);
        if (minNursePerRoom <= 0) {
            return roomsWithoutNurses;
        }

        for (ExplainAssignmentRoom room : rooms) {
            if (room == null || !StringUtils.hasText(room.getId())) {
                continue;
            }

            List<ExplainAssignmentStaff> assigned = assignedStaffByRoom.getOrDefault(room.getId(),
                    Collections.emptyList());
            long nurseCount = assigned.stream().filter(staff -> isRole(staff, "NURSE")).count();
            if (nurseCount < minNursePerRoom) {
                roomsWithoutNurses++;
                criticalIssues.add(String.format(
                        Locale.ROOT,
                        "Assign at least %d nurse(s) to Room %s. Current nurses: %d.",
                        minNursePerRoom,
                        roomLabel(room),
                        nurseCount));
            }
        }

        return roomsWithoutNurses;
    }

    private void detectRoomCapacityViolations(
            List<ExplainAssignmentRoom> rooms,
            ExplainAssignmentConstraints constraints,
            Map<String, List<ExplainAssignmentStaff>> assignedStaffByRoom,
            List<String> criticalIssues) {
        int maxDoctors = positiveOrDefault(constraints.getMaxDoctorPerRoom(), Integer.MAX_VALUE);
        int maxNurses = positiveOrDefault(constraints.getMaxNursePerRoom(), Integer.MAX_VALUE);

        for (ExplainAssignmentRoom room : rooms) {
            if (room == null || !StringUtils.hasText(room.getId())) {
                continue;
            }

            List<ExplainAssignmentStaff> assigned = assignedStaffByRoom.getOrDefault(room.getId(),
                    Collections.emptyList());
            long doctorCount = assigned.stream().filter(staff -> isRole(staff, "DOCTOR")).count();
            long nurseCount = assigned.stream().filter(staff -> isRole(staff, "NURSE")).count();

            if (doctorCount > maxDoctors) {
                criticalIssues.add(String.format(
                        Locale.ROOT,
                        "Room %s has %d doctors while the maximum is %d. Move %d doctor assignment(s).",
                        roomLabel(room),
                        doctorCount,
                        maxDoctors,
                        doctorCount - maxDoctors));
            }

            if (nurseCount > maxNurses) {
                criticalIssues.add(String.format(
                        Locale.ROOT,
                        "Room %s has %d nurses while the maximum is %d. Move %d nurse assignment(s).",
                        roomLabel(room),
                        nurseCount,
                        maxNurses,
                        nurseCount - maxNurses));
            }
        }
    }

    private void detectDepartmentMismatch(
            ExplainAssignmentConstraints constraints,
            List<ExplainAssignmentAssignment> assignments,
            Map<String, ExplainAssignmentStaff> staffById,
            Map<String, ExplainAssignmentRoom> roomById,
            List<String> warningIssues) {
        if (!Boolean.TRUE.equals(constraints.getDepartmentMatchRequired())) {
            return;
        }

        Set<String> seenMessages = new LinkedHashSet<>();

        for (ExplainAssignmentAssignment assignment : assignments) {
            if (assignment == null) {
                continue;
            }

            ExplainAssignmentStaff staff = staffById.get(assignment.getStaffId());
            ExplainAssignmentRoom room = roomById.get(assignment.getRoomId());

            if (staff == null || room == null) {
                continue;
            }

            if (!StringUtils.hasText(staff.getDepartmentId()) || !StringUtils.hasText(room.getDepartmentId())) {
                continue;
            }

            if (Objects.equals(staff.getDepartmentId(), room.getDepartmentId())) {
                continue;
            }

            String message = String.format(
                    Locale.ROOT,
                    "%s is assigned to Room %s with a department mismatch. Move this assignment to a matching department room.",
                    staffLabel(staff),
                    roomLabel(room));

            if (seenMessages.add(message)) {
                warningIssues.add(message);
            }
        }
    }

    private List<ExplainAssignmentReason> buildReasons(
            int assignmentCount,
            int roomCount,
            int staffCount,
            int overloadedCount,
            int roomsWithoutNurses,
            int warningCount,
            int criticalCount) {
        List<ExplainAssignmentReason> reasons = new ArrayList<>();

        reasons.add(ExplainAssignmentReason.builder()
                .title("Coverage distribution")
                .description(String.format(
                        Locale.ROOT,
                        "%d assignment(s) were evaluated across %d room(s) and %d staff member(s) to verify baseline coverage.",
                        assignmentCount,
                        roomCount,
                        staffCount))
                .build());

        reasons.add(ExplainAssignmentReason.builder()
                .title("Workload balance")
                .description(String.format(
                        Locale.ROOT,
                        "%d staff member(s) exceed recommended load, increasing care continuity risk and handoff pressure.",
                        overloadedCount))
                .build());

        reasons.add(ExplainAssignmentReason.builder()
                .title("Constraint validation")
                .description(String.format(
                        Locale.ROOT,
                        "%d critical and %d warning issue(s) were identified, including %d room(s) without minimum nurse coverage.",
                        criticalCount,
                        warningCount,
                        roomsWithoutNurses))
                .build());

        return reasons;
    }

    private String buildDoctorSummary(
            List<ExplainAssignmentStaff> staffList,
            Map<String, List<ExplainAssignmentStaff>> assignedStaffByRoom,
            ExplainAssignmentConstraints constraints) {
        long doctorCount = staffList.stream().filter(staff -> isRole(staff, "DOCTOR")).count();
        int maxDoctorPerRoom = positiveOrDefault(constraints.getMaxDoctorPerRoom(), 0);

        long overloadedDoctorRooms = assignedStaffByRoom.values().stream()
                .mapToLong(staff -> staff.stream().filter(item -> isRole(item, "DOCTOR")).count())
                .filter(count -> count > maxDoctorPerRoom && maxDoctorPerRoom > 0)
                .count();

        return String.format(
                Locale.ROOT,
                "%d doctor(s) are in scope; %d room(s) exceed the doctor-per-room cap.",
                doctorCount,
                overloadedDoctorRooms);
    }

    private String buildRoomSummary(List<ExplainAssignmentRoom> rooms, int assignmentCount, int roomsWithoutNurses) {
        return String.format(
                Locale.ROOT,
                "%d room(s) and %d assignment(s) reviewed; %d room(s) are missing required nurse coverage.",
                rooms.size(),
                assignmentCount,
                roomsWithoutNurses);
    }

    private String buildDepartmentSummary(ExplainAssignmentConstraints constraints, List<String> warningIssues) {
        if (!Boolean.TRUE.equals(constraints.getDepartmentMatchRequired())) {
            return "Department matching is not enforced by the current constraint profile.";
        }

        return String.format(
                Locale.ROOT,
                "Department matching is enforced; %d warning(s) require reassignment review.",
                warningIssues.size());
    }

    private List<String> buildSummaryMessages(
            List<String> criticalIssues,
            List<String> warningIssues,
            List<String> infoIssues) {
        List<String> summaryMessages = new ArrayList<>();

        summaryMessages.addAll(criticalIssues.stream().limit(2).collect(Collectors.toList()));
        if (summaryMessages.size() < 3) {
            summaryMessages
                    .addAll(warningIssues.stream().limit(3 - summaryMessages.size()).collect(Collectors.toList()));
        }
        if (summaryMessages.isEmpty() && !infoIssues.isEmpty()) {
            summaryMessages.add(infoIssues.get(0));
        }

        return summaryMessages;
    }

    private int positiveOrDefault(Integer value, int fallback) {
        if (value == null || value < 0) {
            return fallback;
        }
        return value;
    }

    private String resolveStatus(List<String> criticalIssues, List<String> warningIssues) {
        if (!criticalIssues.isEmpty()) {
            return "critical";
        }
        if (!warningIssues.isEmpty()) {
            return "warning";
        }
        return "valid";
    }

    private boolean isRole(ExplainAssignmentStaff staff, String role) {
        return staff != null && StringUtils.hasText(staff.getRole()) && role.equalsIgnoreCase(staff.getRole());
    }

    private String staffLabel(ExplainAssignmentStaff staff) {
        String fullName = (safeText(staff.getFirstName()) + " " + safeText(staff.getLastName())).trim();
        if (StringUtils.hasText(fullName)) {
            return fullName;
        }
        return "Staff " + safeText(staff.getId());
    }

    private String roomLabel(ExplainAssignmentRoom room) {
        if (StringUtils.hasText(room.getRoomNumber())) {
            return room.getRoomNumber();
        }
        return safeText(room.getId());
    }

    private String safeText(String value) {
        return value == null ? "" : value;
    }
}
