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

    public ChatResponseDTO dispatch(String intent, UUID hospitalId, ChatContextDTO context, Map<String, Object> entities) {
        return switch (intent) {
            case "analyze_assignments" -> handleAnalyzeAssignments(hospitalId);
            case "fix_overload" -> handleFixOverload(hospitalId);
            case "get_staff_info" -> handleGetStaffInfo(hospitalId, context, entities);
                case "get_staff_rooms" -> handleGetStaffRooms(hospitalId, context, entities);
            case "get_room_issues" -> handleGetRoomIssues(hospitalId);
            case "explain_assignment" -> handleExplainAssignment(hospitalId, context, entities);
                case "general_question_intro" -> handleGeneralQuestionIntro();
                case "follow_up_recommendation" -> handleFollowUpRecommendation(entities);
            default -> handleGeneralQuestion(hospitalId, context);
        };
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
            data.put("recommendations", List.of("Retry auto-assign after checking Python engine availability."));

            return ChatResponseDTO.builder()
                    .message("Unable to run overload fix right now. The assignment engine call failed.")
                    .data(data)
                    .actions(List.of(
                            action("Retry Fix", "fix_overload"),
                            action("View Analysis", "analyze_assignments")))
                    .build();
        }
    }

    private ChatResponseDTO handleGetStaffInfo(UUID hospitalId, ChatContextDTO context, Map<String, Object> entities) {
        UUID staffId = resolveStaffId(context, entities);
        String email = entities != null && entities.get("email") != null ? entities.get("email").toString() : null;
        String firstName = entities != null && entities.get("firstName") != null ? entities.get("firstName").toString() : null;
        String lastName = entities != null && entities.get("lastName") != null ? entities.get("lastName").toString() : null;

        log.info("Resolving staff using: id={}, email={}, firstName={}, lastName={}", staffId, email, firstName, lastName);

        Hospital hospital = hospitalRepository.findById(hospitalId)
                .orElseThrow(() -> new ResourceNotFoundException("Hospital not found: " + hospitalId));

        Staff staff = null;
        if (staffId != null) {
            staff = staffRepository.findByIdAndHospitalId(staffId, hospitalId).orElse(null);
        } else if (StringUtils.hasText(email)) {
            staff = staffRepository.findByEmailAndHospitalId(email, hospitalId).orElse(null);
        } else if (StringUtils.hasText(firstName) || StringUtils.hasText(lastName)) {
            String fName = StringUtils.hasText(firstName) ? firstName : "";
            String lName = StringUtils.hasText(lastName) ? lastName : "";
            List<Staff> matches = staffRepository.findByHospitalIdAndFirstNameContainingIgnoreCaseOrHospitalIdAndLastNameContainingIgnoreCase(hospitalId, fName, hospitalId, lName);
            
            if (matches.size() > 1) {
                Map<String, Object> data = new LinkedHashMap<>();
                List<Map<String, String>> options = matches.stream().map(s -> Map.of(
                    "name", (s.getFirstName() + " " + s.getLastName()).trim(),
                    "email", s.getEmail() != null ? s.getEmail() : "N/A",
                    "id", s.getId().toString()
                )).toList();
                
                data.put("matches", options);
                data.put("issues", List.of("Multiple staff members found."));
                data.put("recommendations", List.of("Please clarify which staff member you meant by providing their ID or exact email."));
                
                return ChatResponseDTO.builder()
                        .message("I found multiple staff members matching that name. Could you clarify which one you mean?")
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
        AssignmentExplanationResponse explanation = assignmentExplanationService.explainAssignmentForStaff(hospitalId, staffId);

        Map<String, Object> staffInfo = new LinkedHashMap<>();
        if (detail != null && detail.getStaff() != null) {
            staffInfo.put("name", (detail.getStaff().getFirstName() + " " + detail.getStaff().getLastName()).trim());
            staffInfo.put("role", detail.getStaff().getRole() != null ? detail.getStaff().getRole().name() : "N/A");
            staffInfo.put("department", staff != null && staff.getDepartment() != null ? staff.getDepartment().getName() : "N/A");
            staffInfo.put("email", detail.getStaff().getEmail() != null ? detail.getStaff().getEmail() : "N/A");
        }
        
        List<String> assignedRooms = new ArrayList<>();
        if (detail != null && detail.getAssignedRooms() != null) {
            detail.getAssignedRooms().forEach(ar -> assignedRooms.add(ar.getRoomNumber()));
        }
        staffInfo.put("assignments", assignedRooms);
        staffInfo.put("workload", String.format(Locale.ROOT, "%d rooms assigned", detail != null ? detail.getAssignedRoomCount() : 0));

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("staff", staffInfo);
        // Exclude explanation DTO entirely because it contains AssignmentExplanationStaffSummary which has IDs.
        // We only include human-readable risks and recommendations.
        data.put("issues", explanation != null && explanation.getRisks() != null ? explanation.getRisks() : List.of());
        data.put("recommendations", explanation != null && explanation.getRecommendations() != null ? explanation.getRecommendations() : List.of());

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

    private ChatResponseDTO handleGetRoomIssues(UUID hospitalId) {
        GlobalAssignmentAnalysisResponse analysis = assignmentAnalysisService.analyzeGlobal(hospitalId);

        List<GlobalAssignmentIssueItem> critical = analysis.getIssues() != null && analysis.getIssues().getCritical() != null
                ? analysis.getIssues().getCritical()
                : List.of();

        List<GlobalAssignmentIssueItem> warnings = analysis.getIssues() != null && analysis.getIssues().getWarnings() != null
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

            private ChatResponseDTO handleGetStaffRooms(UUID hospitalId, ChatContextDTO context, Map<String, Object> entities) {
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
                        .orElseThrow(() -> new ResourceNotFoundException("Hospital not found: " + hospitalId)));

                String normalizedQuery = staffQuery.toLowerCase(Locale.ROOT);
                selectedStaff = staffInHospital.stream()
                    .sorted(Comparator.comparing(staff -> String.format("%s %s",
                        staff.getFirstName() == null ? "" : staff.getFirstName(),
                        staff.getLastName() == null ? "" : staff.getLastName())))
                    .filter(staff -> {
                    String fullName = ((staff.getFirstName() == null ? "" : staff.getFirstName()) + " "
                        + (staff.getLastName() == null ? "" : staff.getLastName())).trim().toLowerCase(Locale.ROOT);
                    return fullName.contains(normalizedQuery);
                    })
                    .findFirst()
                    .orElse(null);
            }

            if (selectedStaff == null) {
                Map<String, Object> data = new LinkedHashMap<>();
                data.put("issues", List.of("I could not identify the requested staff member."));
                data.put("recommendations", List.of("Try asking with first or last name, for example: where is doctor sara assigned?"));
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
                    item.put("department", room.getDepartment() != null ? room.getDepartment().getName() : "N/A");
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
                : String.format(Locale.ROOT, "%s is assigned to %d room(s).", safeName, roomData.size());

            return ChatResponseDTO.builder()
                .message(message)
                .data(data)
                .actions(List.of(
                    action("Explain Assignment", "explain_assignment"),
                    action("Analyze Assignments", "analyze_assignments")))
                .build();
            }

    private ChatResponseDTO handleExplainAssignment(UUID hospitalId, ChatContextDTO context, Map<String, Object> entities) {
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

        AssignmentExplanationResponse explanation = assignmentExplanationService.explainAssignmentForStaff(hospitalId, staffId);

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
            return handleGetStaffInfo(hospitalId, context, Map.of("staffId", context.getStaffId().toString()));
        }

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("issues", List.of());
        data.put("recommendations", List.of("Ask to analyze assignments, fix overload, or explain a staff assignment."));

        return ChatResponseDTO.builder()
            .message("I can help analyze assignments, fix overload, or explain staff workload. What would you like to do?")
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
