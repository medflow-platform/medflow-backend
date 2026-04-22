package com.medflow.hospitalservice.service;

import com.medflow.hospitalservice.dto.AssignmentExplanationResponse;
import com.medflow.hospitalservice.dto.AutoAssignResultDTO;
import com.medflow.hospitalservice.dto.GlobalAssignmentAnalysisResponse;
import com.medflow.hospitalservice.dto.GlobalAssignmentIssueItem;
import com.medflow.hospitalservice.dto.StaffDetailResponse;
import com.medflow.hospitalservice.dto.chat.ChatActionDTO;
import com.medflow.hospitalservice.dto.chat.ChatContextDTO;
import com.medflow.hospitalservice.dto.chat.ChatResponseDTO;
import com.medflow.hospitalservice.entity.Hospital;
import com.medflow.hospitalservice.entity.Room;
import com.medflow.hospitalservice.entity.Staff;
import com.medflow.hospitalservice.entity.enums.StaffRole;
import com.medflow.hospitalservice.exception.ResourceNotFoundException;
import com.medflow.hospitalservice.repository.HospitalRepository;
import com.medflow.hospitalservice.repository.RoomRepository;
import com.medflow.hospitalservice.repository.StaffRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.concurrent.ThreadLocalRandom;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class ChatActionDispatcher {

        private final AssignmentAnalysisService assignmentAnalysisService;
        private final AssignmentExplanationService assignmentExplanationService;
        private final AutoAssignService autoAssignService;
        private final StaffService staffService;
        private final HospitalRepository hospitalRepository;
        private final RoomRepository roomRepository;
        private final StaffRepository staffRepository;

        public ChatResponseDTO dispatch(String intent, UUID hospitalId, ChatContextDTO context,
                        Map<String, Object> entities) {
                return switch (intent) {
                        case "analyze_assignments" -> handleAnalyzeAssignments(hospitalId);
                        case "fix_overload" -> handleFixOverload(hospitalId);
                        case "get_all_staff" -> handleGetAllStaff(hospitalId);
                        case "get_all_doctors" -> handleGetAllDoctors(hospitalId);
                        case "get_all_nurses" -> handleGetAllNurses(hospitalId);
                        case "get_staff_info" -> handleGetStaffInfo(hospitalId, context, entities);
                        case "get_staff_rooms" -> handleGetStaffRooms(hospitalId, context, entities);
                        case "get_room_issues" -> handleGetRoomIssues(hospitalId);
                        case "explain_assignment" -> handleExplainAssignment(hospitalId, context, entities);
                        case "general_question_intro" -> handleGeneralQuestionIntro();
                        case "follow_up_recommendation" -> handleFollowUpRecommendation(entities);
                        default -> handleGeneralQuestion(hospitalId, context);
                };
        }

        private ChatResponseDTO handleGetAllStaff(UUID hospitalId) {
                return handleGetStaffListByRole(hospitalId, null, "staff members");
        }

        private ChatResponseDTO handleGetAllDoctors(UUID hospitalId) {
                return handleGetStaffListByRole(hospitalId, StaffRole.DOCTOR, "doctors");
        }

        private ChatResponseDTO handleGetAllNurses(UUID hospitalId) {
                return handleGetStaffListByRole(hospitalId, StaffRole.NURSE, "nurses");
        }

        private ChatResponseDTO handleGetStaffListByRole(UUID hospitalId, StaffRole role, String label) {
                List<Staff> staffList = role == null
                                ? staffRepository.findByHospitalId(hospitalId)
                                : staffRepository.findByHospitalIdAndRole(hospitalId, role);

                List<Map<String, Object>> staffData = staffList.stream()
                                .sorted(Comparator.comparing(
                                                staff -> ((staff.getFirstName() == null ? "" : staff.getFirstName())
                                                                + " "
                                                                + (staff.getLastName() == null ? ""
                                                                                : staff.getLastName()))
                                                                .trim(),
                                                String.CASE_INSENSITIVE_ORDER))
                                .map(staff -> {
                                        Map<String, Object> row = new LinkedHashMap<>();
                                        String fullName = ((staff.getFirstName() == null ? "" : staff.getFirstName())
                                                        + " "
                                                        + (staff.getLastName() == null ? "" : staff.getLastName()))
                                                        .trim();
                                        row.put("name", StringUtils.hasText(fullName) ? fullName : "Unknown");
                                        row.put("email", StringUtils.hasText(staff.getEmail()) ? staff.getEmail()
                                                        : "N/A");
                                        row.put("role", staff.getRole() != null ? staff.getRole().name() : "N/A");
                                        row.put("department",
                                                        (staff.getDepartment() != null && StringUtils
                                                                        .hasText(staff.getDepartment().getName()))
                                                                                        ? staff.getDepartment()
                                                                                                        .getName()
                                                                                        : "Not assigned");
                                        row.put("status", staff.getStatus() != null ? staff.getStatus().name() : "N/A");
                                        row.put("assignedRooms",
                                                        staff.getAssignedRooms() != null
                                                                        ? staff.getAssignedRooms().size()
                                                                        : 0);
                                        return row;
                                })
                                .toList();

                Map<String, Object> data = new LinkedHashMap<>();
                data.put("staff", staffData);
                data.put("issues", List.of());
                data.put("recommendations", List.of());

                String message = String.format(Locale.ROOT, "Found %d %s.", staffData.size(), label);

                return ChatResponseDTO.builder()
                                .message(message)
                                .data(data)
                                .actions(List.of(
                                                action("Get Staff Info", "get_staff_info"),
                                                action("Analyze Assignments", "analyze_assignments"),
                                                action("Get Room Issues", "get_room_issues")))
                                .build();
        }

        private ChatResponseDTO handleGeneralQuestionIntro() {
                List<String> intros = List.of(
                                "I'm your MedFlow assistant. I help manage assignments and workload.",
                                "I'm here to help with staffing and assignment decisions in MedFlow.");

                String message = intros.get(ThreadLocalRandom.current().nextInt(intros.size()))
                                + " You can ask me to analyze assignments, fix overload, or explain staff workload.";

                Map<String, Object> data = new LinkedHashMap<>();
                data.put("issues", List.of());
                data.put("recommendations", List.of());

                return ChatResponseDTO.builder()
                                .message(message)
                                .data(data)
                                .actions(List.of(
                                                action("Analyze Assignments", "analyze_assignments"),
                                                action("Fix Overload", "fix_overload"),
                                                action("Explain Staff Workload", "explain_assignment")))
                                .build();
        }

        @SuppressWarnings("unchecked")
        private ChatResponseDTO handleFollowUpRecommendation(Map<String, Object> entities) {
                Object rawLastData = entities == null ? null : entities.get("lastData");
                Map<String, Object> lastData = rawLastData instanceof Map<?, ?>
                                ? (Map<String, Object>) rawLastData
                                : Map.of();

                Object recommendations = lastData.getOrDefault("recommendations", List.of());
                Object issues = lastData.getOrDefault("issues", List.of());

                Map<String, Object> data = new LinkedHashMap<>();
                data.put("issues", issues);
                data.put("recommendations", recommendations);

                return ChatResponseDTO.builder()
                                .message("Based on the latest analysis, here are the recommended next steps.")
                                .data(data)
                                .actions(List.of(
                                                action("Apply Fix", "fix_overload"),
                                                action("View Analysis", "analyze_assignments")))
                                .build();
        }

        private ChatResponseDTO handleAnalyzeAssignments(UUID hospitalId) {
                GlobalAssignmentAnalysisResponse analysis = assignmentAnalysisService.analyzeGlobal(hospitalId);

                String summary = analysis.getOverallEvaluation() != null
                                ? analysis.getOverallEvaluation().getSummary()
                                : "Global assignment analysis is available.";

                Map<String, Object> data = new LinkedHashMap<>();
                data.put("analysis", analysis);
                data.put("issues", analysis.getIssues());
                data.put("recommendations", analysis.getRecommendations());

                return ChatResponseDTO.builder()
                                .message(summary)
                                .data(data)
                                .actions(List.of(
                                                action("Apply Fix", "fix_overload"),
                                                action("View Room Issues", "get_room_issues"),
                                                action("Refresh Analysis", "analyze_assignments")))
                                .build();
        }

        private ChatResponseDTO handleFixOverload(UUID hospitalId) {
                try {
                        AutoAssignResultDTO result = autoAssignService.autoAssignStaffToRooms(hospitalId);

                        Map<String, Object> data = new LinkedHashMap<>();
                        data.put("result", result);
                        data.put("issues", List.of());
                        data.put("recommendations", List.of());

                        String message = result.getMessage() != null
                                        ? result.getMessage()
                                        : "Auto-fix operation completed.";

                        return ChatResponseDTO.builder()
                                        .message(message)
                                        .data(data)
                                        .actions(List.of(
                                                        action("View Global Analysis", "analyze_assignments"),
                                                        action("View Room Issues", "get_room_issues"),
                                                        action("Run Fix Again", "fix_overload")))
                                        .build();
                } catch (Exception ex) {
                        log.error("Fix overload failed for hospital {}", hospitalId, ex);
                        Map<String, Object> data = new LinkedHashMap<>();
                        data.put("issues", List.of(ex.getMessage()));
                        data.put("recommendations",
                                        List.of("Retry auto-assign after checking Python engine availability."));

                        return ChatResponseDTO.builder()
                                        .message("Unable to run overload fix right now. The assignment engine call failed.")
                                        .data(data)
                                        .actions(List.of(
                                                        action("Retry Fix", "fix_overload"),
                                                        action("View Analysis", "analyze_assignments")))
                                        .build();
                }
        }

        private ChatResponseDTO handleGetStaffInfo(UUID hospitalId, ChatContextDTO context,
                        Map<String, Object> entities) {
                UUID staffId = resolveStaffId(context, entities);
                String email = entities != null && entities.get("email") != null ? entities.get("email").toString()
                                : null;
                String firstName = entities != null && entities.get("firstName") != null
                                ? entities.get("firstName").toString()
                                : null;
                String lastName = entities != null && entities.get("lastName") != null
                                ? entities.get("lastName").toString()
                                : null;

                log.info("Resolving staff using: id={}, email={}, firstName={}, lastName={}", staffId, email, firstName,
                                lastName);

                Hospital hospital = hospitalRepository.findById(hospitalId)
                                .orElseThrow(() -> new ResourceNotFoundException("Hospital not found: " + hospitalId));

                Staff staff = null;
                if (staffId != null) {
                        staff = staffRepository.findByIdAndHospitalId(staffId, hospitalId).orElse(null);
                } else if (StringUtils.hasText(email)) {
                        staff = staffRepository.findByEmailAndHospitalId(email, hospitalId).orElse(null);
                } else if (StringUtils.hasText(firstName) || StringUtils.hasText(lastName)) {
                        List<Staff> matches = findStaffMatchesByName(hospitalId, firstName, lastName);

                        if (matches.size() > 1) {
                                log.info("Multiple staff matches found: {}", matches.size());

                                List<Map<String, String>> options = matches.stream()
                                                .sorted(Comparator.comparing(staffMember -> String.format("%s %s",
                                                                staffMember.getFirstName() == null ? ""
                                                                                : staffMember.getFirstName(),
                                                                staffMember.getLastName() == null ? ""
                                                                                : staffMember.getLastName())))
                                                .map(staffMember -> {
                                                        Map<String, String> option = new LinkedHashMap<>();
                                                        option.put("name",
                                                                        ((staffMember.getFirstName() == null ? ""
                                                                                        : staffMember.getFirstName())
                                                                                        + " "
                                                                                        + (staffMember.getLastName() == null
                                                                                                        ? ""
                                                                                                        : staffMember.getLastName()))
                                                                                        .trim());
                                                        option.put("email",
                                                                        staffMember.getEmail() != null
                                                                                        ? staffMember.getEmail()
                                                                                        : "N/A");
                                                        option.put("id", staffMember.getId() != null
                                                                        ? staffMember.getId().toString()
                                                                        : "N/A");
                                                        return option;
                                                })
                                                .toList();

                                StringBuilder message = new StringBuilder();
                                message.append(
                                                String.format(Locale.ROOT,
                                                                "I found %d staff members with that name:\n\n",
                                                                matches.size()));
                                for (Map<String, String> option : options) {
                                        message.append("- ")
                                                        .append(option.get("name"))
                                                        .append(" (")
                                                        .append(option.get("email"))
                                                        .append(")\n");
                                }
                                message.append(
                                                "\nPlease tell me which one you mean by sharing the email address (preferred) or staff ID.");

                                Map<String, Object> data = new LinkedHashMap<>();
                                data.put("pendingClarification", true);
                                data.put("lastCandidates", options);
                                data.put("issues", List.of("Multiple staff members matched the request."));
                                data.put("recommendations",
                                                List.of("Reply with the staff email address or staff ID to continue."));

                                return ChatResponseDTO.builder()
                                                .message(message.toString().trim())
                                                .data(data)
                                                .actions(List.of())
                                                .build();
                        } else if (matches.size() == 1) {
                                staff = matches.get(0);
                        }
                }

                if (staff == null) {
                        Map<String, Object> data = new LinkedHashMap<>();
                        data.put("issues", List.of("No staff found with the provided details."));
                        data.put("recommendations", List.of("Ensure the ID, email, or name is correct."));
                        return ChatResponseDTO.builder()
                                        .message("Please provide a staff ID, email, or name to retrieve staff information.")
                                        .data(data)
                                        .actions(List.of(action("Analyze Assignments", "analyze_assignments")))
                                        .build();
                }

                staffId = staff.getId();

                StaffDetailResponse detail = staffService.getDetail(staffId, hospital);
                AssignmentExplanationResponse explanation = assignmentExplanationService.explainAssignmentForStaff(
                                hospitalId,
                                staffId);

                Map<String, Object> staffInfo = new LinkedHashMap<>();
                if (detail != null && detail.getStaff() != null) {
                        staffInfo.put("name", (detail.getStaff().getFirstName() + " " + detail.getStaff().getLastName())
                                        .trim());
                        staffInfo.put("role", detail.getStaff().getRole() != null ? detail.getStaff().getRole().name()
                                        : "N/A");
                        staffInfo.put("email",
                                        detail.getStaff().getEmail() != null ? detail.getStaff().getEmail() : "N/A");
                }

                Set<String> departments = new TreeSet<>();
                if (detail != null && detail.getAssignedRooms() != null) {
                        detail.getAssignedRooms().stream()
                                        .map(assignedRoom -> assignedRoom.getDepartmentName())
                                        .filter(StringUtils::hasText)
                                        .forEach(departments::add);
                }

                if (departments.isEmpty() && staff != null && staff.getDepartment() != null
                                && StringUtils.hasText(staff.getDepartment().getName())) {
                        departments.add(staff.getDepartment().getName());
                }

                log.info("Staff departments resolved: {}", departments);

                String departmentSummary;
                if (departments.isEmpty()) {
                        departmentSummary = "Department: Not assigned";
                        staffInfo.put("department", "Not assigned");
                } else if (departments.size() == 1) {
                        String departmentName = departments.iterator().next();
                        departmentSummary = "Department: " + departmentName;
                        staffInfo.put("department", departmentName);
                } else {
                        String joinedDepartments = String.join(", ", departments);
                        departmentSummary = "Departments: " + joinedDepartments;
                        staffInfo.put("department", joinedDepartments);
                }
                staffInfo.put("departmentSummary", departmentSummary);
                staffInfo.put("departments", new ArrayList<>(departments));

                List<String> assignedRooms = new ArrayList<>();
                if (detail != null && detail.getAssignedRooms() != null) {
                        detail.getAssignedRooms().forEach(ar -> assignedRooms.add(ar.getRoomNumber()));
                }
                staffInfo.put("assignments", assignedRooms);
                staffInfo.put("workload",
                                String.format(Locale.ROOT, "%d rooms assigned",
                                                detail != null ? detail.getAssignedRoomCount() : 0));

                Map<String, Object> data = new LinkedHashMap<>();
                data.put("staff", staffInfo);
                // Exclude explanation DTO entirely because it contains
                // AssignmentExplanationStaffSummary which has IDs.
                // We only include human-readable risks and recommendations.
                data.put("issues", explanation != null && explanation.getRisks() != null ? explanation.getRisks()
                                : List.of());
                data.put("recommendations",
                                explanation != null && explanation.getRecommendations() != null
                                                ? explanation.getRecommendations()
                                                : List.of());

                String name = detail.getStaff() != null
                                ? (detail.getStaff().getFirstName() + " " + detail.getStaff().getLastName()).trim()
                                : "Selected staff";

                return ChatResponseDTO.builder()
                                .message(String.format(Locale.ROOT, "Staff insight ready for %s.", name))
                                .data(data)
                                .actions(List.of(
                                                action("Explain Assignment", "explain_assignment"),
                                                action("Analyze Assignments", "analyze_assignments"),
                                                action("Apply Fix", "fix_overload")))
                                .build();
        }

        private List<Staff> findStaffMatchesByName(UUID hospitalId, String firstName, String lastName) {
                String normalizedFirstName = normalizeNamePart(firstName);
                String normalizedLastName = normalizeNamePart(lastName);

                if (!StringUtils.hasText(normalizedFirstName) && !StringUtils.hasText(normalizedLastName)) {
                        return List.of();
                }

                return staffRepository.findByHospitalId(hospitalId).stream()
                                .filter(staffMember -> matchesByName(staffMember, normalizedFirstName,
                                                normalizedLastName))
                                .toList();
        }

        private boolean matchesByName(Staff staffMember, String normalizedFirstName, String normalizedLastName) {
                String staffFirstName = normalizeNamePart(staffMember.getFirstName());
                String staffLastName = normalizeNamePart(staffMember.getLastName());
                String fullName = (staffFirstName + " " + staffLastName).trim();

                boolean hasFirstNameFilter = StringUtils.hasText(normalizedFirstName);
                boolean hasLastNameFilter = StringUtils.hasText(normalizedLastName);

                if (hasFirstNameFilter && hasLastNameFilter) {
                        String fullQuery = (normalizedFirstName + " " + normalizedLastName).trim();
                        return (staffFirstName.contains(normalizedFirstName)
                                        && staffLastName.contains(normalizedLastName))
                                        || fullName.contains(fullQuery);
                }

                if (hasFirstNameFilter) {
                        return staffFirstName.contains(normalizedFirstName) || fullName.contains(normalizedFirstName);
                }

                return staffLastName.contains(normalizedLastName) || fullName.contains(normalizedLastName);
        }

        private String normalizeNamePart(String value) {
                if (!StringUtils.hasText(value)) {
                        return "";
                }
                return value.trim().toLowerCase(Locale.ROOT);
        }

        private ChatResponseDTO handleGetRoomIssues(UUID hospitalId) {
                GlobalAssignmentAnalysisResponse analysis = assignmentAnalysisService.analyzeGlobal(hospitalId);

                List<GlobalAssignmentIssueItem> critical = analysis.getIssues() != null
                                && analysis.getIssues().getCritical() != null
                                                ? analysis.getIssues().getCritical()
                                                : List.of();

                List<GlobalAssignmentIssueItem> warnings = analysis.getIssues() != null
                                && analysis.getIssues().getWarnings() != null
                                                ? analysis.getIssues().getWarnings()
                                                : List.of();

                List<GlobalAssignmentIssueItem> roomIssues = new ArrayList<>();
                for (GlobalAssignmentIssueItem issue : critical) {
                        if (isCapacityIssue(issue)) {
                                roomIssues.add(issue);
                        }
                }
                for (GlobalAssignmentIssueItem issue : warnings) {
                        if (isCapacityIssue(issue)) {
                                roomIssues.add(issue);
                        }
                }

                Map<String, Object> data = new LinkedHashMap<>();
                data.put("issues", roomIssues);
                data.put("recommendations", analysis.getRecommendations());
                data.put("analysis", analysis);

                String message = String.format(Locale.ROOT, "%d room capacity issue(s) detected.", roomIssues.size());

                return ChatResponseDTO.builder()
                                .message(message)
                                .data(data)
                                .actions(List.of(
                                                action("Apply Fix", "fix_overload"),
                                                action("View Global Analysis", "analyze_assignments")))
                                .build();
        }

        private ChatResponseDTO handleGetStaffRooms(UUID hospitalId, ChatContextDTO context,
                        Map<String, Object> entities) {
                UUID staffId = resolveStaffId(context, entities);

                String staffQuery = entities != null && entities.get("staffQuery") != null
                                ? String.valueOf(entities.get("staffQuery")).trim()
                                : "";

                Staff selectedStaff = null;
                if (staffId != null) {
                        selectedStaff = staffService.getById(staffId);
                } else if (StringUtils.hasText(staffQuery)) {
                        List<Staff> staffInHospital = staffService.getByHospital(
                                        hospitalRepository.findById(hospitalId)
                                                        .orElseThrow(() -> new ResourceNotFoundException(
                                                                        "Hospital not found: " + hospitalId)));

                        String normalizedQuery = staffQuery.toLowerCase(Locale.ROOT);
                        selectedStaff = staffInHospital.stream()
                                        .sorted(Comparator.comparing(staff -> String.format("%s %s",
                                                        staff.getFirstName() == null ? "" : staff.getFirstName(),
                                                        staff.getLastName() == null ? "" : staff.getLastName())))
                                        .filter(staff -> {
                                                String fullName = ((staff.getFirstName() == null ? ""
                                                                : staff.getFirstName()) + " "
                                                                + (staff.getLastName() == null ? ""
                                                                                : staff.getLastName()))
                                                                .trim()
                                                                .toLowerCase(Locale.ROOT);
                                                return fullName.contains(normalizedQuery);
                                        })
                                        .findFirst()
                                        .orElse(null);
                }

                if (selectedStaff == null) {
                        Map<String, Object> data = new LinkedHashMap<>();
                        data.put("issues", List.of("I could not identify the requested staff member."));
                        data.put("recommendations",
                                        List.of("Try asking with first or last name, for example: where is doctor sara assigned?"));
                        return ChatResponseDTO.builder()
                                        .message("I could not find that staff member yet.")
                                        .data(data)
                                        .actions(List.of(action("List Staff", "get_staff_info")))
                                        .build();
                }

                List<Room> rooms = roomRepository.findByAssignedStaff_StaffId(selectedStaff.getId());
                List<Map<String, Object>> roomData = rooms.stream()
                                .map(room -> {
                                        Map<String, Object> item = new LinkedHashMap<>();
                                        item.put("id", room.getId());
                                        item.put("room", room.getRoomNumber());
                                        item.put("department",
                                                        room.getDepartment() != null ? room.getDepartment().getName()
                                                                        : "N/A");
                                        item.put("status", room.getStatus());
                                        return item;
                                })
                                .toList();

                String fullName = ((selectedStaff.getFirstName() == null ? "" : selectedStaff.getFirstName()) + " "
                                + (selectedStaff.getLastName() == null ? "" : selectedStaff.getLastName())).trim();
                String safeName = StringUtils.hasText(fullName) ? fullName : selectedStaff.getId().toString();

                Map<String, Object> data = new LinkedHashMap<>();
                data.put("staffId", selectedStaff.getId());
                data.put("staffName", safeName);
                data.put("rooms", roomData);
                data.put("issues", List.of());
                data.put("recommendations", List.of());

                String message = roomData.isEmpty()
                                ? String.format(Locale.ROOT, "%s currently has no room assignments.", safeName)
                                : String.format(Locale.ROOT, "%s is assigned to %d room(s).", safeName,
                                                roomData.size());

                return ChatResponseDTO.builder()
                                .message(message)
                                .data(data)
                                .actions(List.of(
                                                action("Explain Assignment", "explain_assignment"),
                                                action("Analyze Assignments", "analyze_assignments")))
                                .build();
        }

        private ChatResponseDTO handleExplainAssignment(UUID hospitalId, ChatContextDTO context,
                        Map<String, Object> entities) {
                UUID staffId = resolveStaffId(context, entities);
                if (staffId == null) {
                        Map<String, Object> data = new LinkedHashMap<>();
                        data.put("issues", List.of("Missing staffId for assignment explanation."));
                        data.put("recommendations", List.of("Provide context.staffId or open staff-detail page."));
                        return ChatResponseDTO.builder()
                                        .message("I need a staffId to explain a specific assignment.")
                                        .data(data)
                                        .actions(List.of(action("Get Staff Info", "get_staff_info")))
                                        .build();
                }

                AssignmentExplanationResponse explanation = assignmentExplanationService.explainAssignmentForStaff(
                                hospitalId,
                                staffId);

                Map<String, Object> data = new LinkedHashMap<>();
                data.put("explanation", explanation);
                data.put("issues", explanation.getRisks());
                data.put("recommendations", explanation.getRecommendations());

                String message = "Assignment explanation generated for selected staff.";
                if (explanation.getEvaluation() != null) {
                        message = String.format(Locale.ROOT, "Assignment explanation ready. Score: %d/100.",
                                        explanation.getEvaluation().getScore());
                }

                return ChatResponseDTO.builder()
                                .message(message)
                                .data(data)
                                .actions(List.of(
                                                action("Apply Fix", "fix_overload"),
                                                action("View Global Analysis", "analyze_assignments")))
                                .build();
        }

        private ChatResponseDTO handleGeneralQuestion(UUID hospitalId, ChatContextDTO context) {
                if (context != null && context.getStaffId() != null) {
                        return handleGetStaffInfo(hospitalId, context,
                                        Map.of("staffId", context.getStaffId().toString()));
                }

                Map<String, Object> data = new LinkedHashMap<>();
                data.put("issues", List.of());
                data.put("recommendations",
                                List.of("Ask to analyze assignments, fix overload, or explain a staff assignment."));

                return ChatResponseDTO.builder()
                                .message(
                                                "I can help analyze assignments, fix overload, or explain staff workload. What would you like to do?")
                                .data(data)
                                .actions(List.of(
                                                action("Analyze Assignments", "analyze_assignments"),
                                                action("Fix Overload", "fix_overload"),
                                                action("Get Room Issues", "get_room_issues")))
                                .build();
        }

        private boolean isCapacityIssue(GlobalAssignmentIssueItem issue) {
                if (issue == null || issue.getWhat() == null) {
                        return false;
                }

                String text = issue.getWhat().toLowerCase(Locale.ROOT);
                return text.contains("capacity") || text.contains("exceeds capacity");
        }

        private UUID resolveStaffId(ChatContextDTO context, Map<String, Object> entities) {
                if (context != null && context.getStaffId() != null) {
                        return context.getStaffId();
                }
                if (entities == null) {
                        return null;
                }

                Object value = entities.get("staffId");
                if (value == null) {
                        return null;
                }

                try {
                        return UUID.fromString(String.valueOf(value));
                } catch (IllegalArgumentException ex) {
                        return null;
                }
        }

        private ChatActionDTO action(String label, String type) {
                return ChatActionDTO.builder()
                                .label(label)
                                .type(type)
                                .build();
        }
}
