package com.medflow.hospitalservice.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.medflow.hospitalservice.dto.AssignmentExplanationResponse;
import com.medflow.hospitalservice.dto.AutoAssignResultDTO;
import com.medflow.hospitalservice.dto.ChatRequest;
import com.medflow.hospitalservice.dto.ChatResponse;
import com.medflow.hospitalservice.dto.ChatResponseType;
import com.medflow.hospitalservice.dto.GlobalAssignmentAnalysisResponse;
import com.medflow.hospitalservice.dto.GlobalAssignmentRecommendation;
import com.medflow.hospitalservice.dto.IntentRequest;
import com.medflow.hospitalservice.dto.IntentType;
import com.medflow.hospitalservice.entity.Room;
import com.medflow.hospitalservice.entity.Staff;
import com.medflow.hospitalservice.entity.StaffLoadConfig;
import com.medflow.hospitalservice.entity.enums.RoomStatus;
import com.medflow.hospitalservice.entity.enums.StaffRole;
import com.medflow.hospitalservice.entity.enums.StaffStatus;
import com.medflow.hospitalservice.repository.RoomRepository;
import com.medflow.hospitalservice.repository.RoomStaffRepository;
import com.medflow.hospitalservice.repository.StaffLoadConfigRepository;
import com.medflow.hospitalservice.repository.StaffRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class ChatService {

    private static final String CHATBOT_SYSTEM_PROMPT = """
                        You are a hospital assistant.

                        Your role is to detect user intent and trigger backend actions.

                        IMPORTANT RULES:

                        - NEVER answer with long explanations unless explicitly asked
                        - ALWAYS return JSON when the request matches an intent
                        - DO NOT perform analysis yourself
                        - DO NOT generate assignment summaries

            Available intents:
            - ANALYZE_GLOBAL
            - EXPLAIN_ASSIGNMENT
            - REASSIGN
            - FIX_CRITICAL
            - OPTIMIZE

                        Examples:

                        User: analyze assignment
                        -> { "intent": "ANALYZE_GLOBAL" }

                        User: fix all issues
                        -> { "intent": "FIX_CRITICAL" }

                        User: explain assignment of doctor 2
                        -> { "intent": "EXPLAIN_ASSIGNMENT", "parameters": { "staffName": "doctor 2" } }

                        If no intent matches:
                        -> return { "message": "..." }
            """;

    private final LlmService llmService;
    private final AssignmentExplanationService assignmentExplanationService;
    private final AssignmentAnalysisService assignmentAnalysisService;
    private final AssignmentService assignmentService;
    private final StaffRepository staffRepository;
    private final RoomRepository roomRepository;
    private final RoomStaffRepository roomStaffRepository;
    private final StaffLoadConfigRepository staffLoadConfigRepository;
    private final ObjectMapper objectMapper;

    public ChatResponse chat(UUID hospitalId, ChatRequest request) {
        Map<String, Object> requestContext = normalizeContext(request.getContext());

        log.info("Chat user input for hospital {}: {}", hospitalId, request.getMessage());

        if (isConfirmation(requestContext)) {
            return executeConfirmedAction(hospitalId, requestContext);
        }

        // Enforce strict intent handling for actionable requests without depending on
        // LLM.
        IntentType directIntent = detectIntentByKeyword(normalizeText(request.getMessage()));
        if (directIntent != IntentType.UNKNOWN) {
            IntentRequest directIntentRequest = IntentRequest.builder()
                    .intent(directIntent)
                    .parameters(new LinkedHashMap<>())
                    .build();
            log.info("Direct chat intent detected without LLM: {}", directIntent);
            return routeIntent(hospitalId, directIntentRequest);
        }

        Map<String, Object> lightweightContext = buildLightweightContext(hospitalId, requestContext);
        String prompt = buildPrompt(request.getMessage(), lightweightContext);

        String llmRawOutput = llmService.callLLM(prompt);
        log.info("Chat LLM raw output: {}", llmRawOutput);

        JsonNode parsedNode = parseJsonNode(llmRawOutput);
        if (parsedNode != null && parsedNode.hasNonNull("intent")) {
            IntentRequest intentRequest = toIntentRequest(parsedNode);
            log.info("Parsed chat intent: {}", intentRequest.getIntent());
            return routeIntent(hospitalId, intentRequest);
        }

        String llmMessage = extractMessage(parsedNode, llmRawOutput);
        IntentRequest forcedIntent = forceIntentFromKeywords(request.getMessage(), llmMessage);
        if (forcedIntent != null) {
            log.info("Forced chat intent by keyword fallback: {}", forcedIntent.getIntent());
            return routeIntent(hospitalId, forcedIntent);
        }

        return ChatResponse.builder()
                .type(ChatResponseType.TEXT)
                .message(llmMessage)
                .intent(null)
                .data(Collections.emptyMap())
                .build();
    }

    private ChatResponse routeIntent(UUID hospitalId, IntentRequest intentRequest) {
        IntentType intent = intentRequest.getIntent() == null ? IntentType.UNKNOWN : intentRequest.getIntent();

        return switch (intent) {
            case ANALYZE_GLOBAL -> handleAnalyzeGlobal(hospitalId, intent);
            case EXPLAIN_ASSIGNMENT -> handleExplainAssignment(hospitalId, intent, intentRequest.getParameters());
            case REASSIGN, FIX_CRITICAL, OPTIMIZE -> buildConfirmation(intent, intentRequest.getParameters());
            case UNKNOWN -> ChatResponse.builder()
                    .type(ChatResponseType.TEXT)
                    .message("I could not confidently determine the intent. Please rephrase your request.")
                    .intent(IntentType.UNKNOWN)
                    .data(Collections.emptyMap())
                    .build();
        };
    }

    private ChatResponse handleAnalyzeGlobal(UUID hospitalId, IntentType intent) {
        GlobalAssignmentAnalysisResponse analysis = assignmentAnalysisService.analyzeGlobal(hospitalId);
        return ChatResponse.builder()
                .type(ChatResponseType.RESULT)
                .message("Global assignment analysis completed.")
                .intent(intent)
                .data(Map.of("analysis", analysis))
                .build();
    }

    private ChatResponse handleExplainAssignment(UUID hospitalId, IntentType intent, Map<String, Object> parameters) {
        UUID staffId = extractStaffId(hospitalId, parameters);
        if (staffId == null) {
            return ChatResponse.builder()
                    .type(ChatResponseType.TEXT)
                    .message("Please provide a valid staffId or a staff full name so I can explain the assignment.")
                    .intent(intent)
                    .data(Map.of("required", List.of("staffId or staffName")))
                    .build();
        }

        AssignmentExplanationResponse explanation = assignmentExplanationService.explainAssignmentForStaff(hospitalId,
                staffId);
        return ChatResponse.builder()
                .type(ChatResponseType.RESULT)
                .message("Assignment explanation generated.")
                .intent(intent)
                .data(Map.of("explanation", explanation, "staffId", staffId.toString()))
                .build();
    }

    private ChatResponse buildConfirmation(IntentType intent, Map<String, Object> parameters) {
        Map<String, Object> safeParameters = parameters == null ? Collections.emptyMap() : parameters;
        return ChatResponse.builder()
                .type(ChatResponseType.ACTION_CONFIRMATION)
                .message("This will modify assignments. Confirm?")
                .intent(intent)
                .data(Map.of("parameters", safeParameters))
                .build();
    }

    private ChatResponse executeConfirmedAction(UUID hospitalId, Map<String, Object> context) {
        IntentType intent = parseIntent(context.get("intent"));
        Map<String, Object> parameters = extractMap(context.get("parameters"));

        if (!(intent == IntentType.REASSIGN || intent == IntentType.FIX_CRITICAL || intent == IntentType.OPTIMIZE)) {
            return ChatResponse.builder()
                    .type(ChatResponseType.TEXT)
                    .message("No executable action was provided for confirmation.")
                    .intent(IntentType.UNKNOWN)
                    .data(Collections.emptyMap())
                    .build();
        }

        if (!validateParameters(intent, parameters)) {
            return ChatResponse.builder()
                    .type(ChatResponseType.TEXT)
                    .message("Invalid parameters for action " + intent + ".")
                    .intent(intent)
                    .data(Map.of("parameters", parameters))
                    .build();
        }

        if (intent == IntentType.FIX_CRITICAL) {
            return executeFixCritical(hospitalId);
        }

        AutoAssignResultDTO result = assignmentService.executeAction(intent, hospitalId, parameters);
        log.info("Executed confirmed action {} for hospital {}", intent, hospitalId);

        return ChatResponse.builder()
                .type(ChatResponseType.RESULT)
                .message("Action executed successfully.")
                .intent(intent)
                .data(Map.of("result", result))
                .build();
    }

    private ChatResponse executeFixCritical(UUID hospitalId) {
        GlobalAssignmentAnalysisResponse analysis = assignmentAnalysisService.analyzeGlobal(hospitalId);
        List<Map<String, Object>> changes = new ArrayList<>();
        List<String> blockedReasons = new ArrayList<>();

        List<GlobalAssignmentRecommendation> recommendations = analysis == null || analysis.getRecommendations() == null
                ? List.of()
                : analysis.getRecommendations();

        for (GlobalAssignmentRecommendation recommendation : recommendations) {
            UUID staffId = parseUuid(recommendation.getStaffId());
            UUID fromRoomId = parseUuid(recommendation.getFromRoomId());
            UUID toRoomId = parseUuid(recommendation.getToRoomId());
            if (staffId == null || fromRoomId == null || toRoomId == null) {
                if ("NO_FIX".equalsIgnoreCase(String.valueOf(recommendation.getActionType()))
                        && StringUtils.hasText(recommendation.getReason())) {
                    blockedReasons.add(recommendation.getReason());
                }
                continue;
            }

            try {
                Map<String, Object> change = assignmentService.reassign(hospitalId, staffId, fromRoomId, toRoomId);
                change.putIfAbsent("action", recommendation.getAction());
                change.putIfAbsent("linkedIssue", recommendation.getLinkedIssue());
                changes.add(change);
            } catch (RuntimeException ex) {
                log.warn("Failed to execute FIX_CRITICAL recommendation for staff {} from room {} to room {}",
                        staffId, fromRoomId, toRoomId, ex);
                Map<String, Object> failure = new LinkedHashMap<>();
                failure.put("status", "FAILED");
                failure.put("staffId", staffId.toString());
                failure.put("fromRoomId", fromRoomId.toString());
                failure.put("toRoomId", toRoomId.toString());
                failure.put("message", ex.getMessage());
                changes.add(failure);
            }
        }

        GlobalAssignmentAnalysisResponse updatedAnalysis = assignmentAnalysisService.analyzeGlobal(hospitalId);
        String message = changes.isEmpty()
                ? (blockedReasons.isEmpty()
                        ? "No executable critical fixes were available."
                        : "No executable critical fixes were available: " + blockedReasons.get(0))
                : "Fix applied successfully.";

        return ChatResponse.builder()
                .type(ChatResponseType.RESULT)
                .message(message)
                .intent(IntentType.FIX_CRITICAL)
                .data(Map.of(
                        "changes", changes,
                        "blockedReasons", blockedReasons,
                        "newAnalysis", updatedAnalysis))
                .build();
    }

    private boolean validateParameters(IntentType intent, Map<String, Object> parameters) {
        if (intent != IntentType.REASSIGN) {
            return true;
        }

        Object roomId = parameters.get("roomId");
        if (roomId == null) {
            return true;
        }

        try {
            UUID.fromString(String.valueOf(roomId));
            return true;
        } catch (IllegalArgumentException ex) {
            return false;
        }
    }

    private Map<String, Object> buildLightweightContext(UUID hospitalId, Map<String, Object> extraContext) {
        List<Staff> staff = staffRepository.findByHospitalId(hospitalId);
        List<Room> rooms = roomRepository.findByHospitalId(hospitalId);
        List<StaffLoadConfig> configs = staffLoadConfigRepository.findAll();

        long activeStaff = staff.stream().filter(item -> item.getStatus() == StaffStatus.ACTIVE).count();
        Map<StaffRole, Long> roleCounts = staff.stream()
                .filter(item -> item.getRole() != null)
                .collect(Collectors.groupingBy(Staff::getRole, () -> new EnumMap<>(StaffRole.class),
                        Collectors.counting()));

        long maintenanceRooms = rooms.stream().filter(item -> item.getStatus() == RoomStatus.MAINTENANCE).count();
        long openRooms = rooms.size() - maintenanceRooms;
        long unassignedOpenRooms = rooms.stream()
                .filter(item -> item.getStatus() != RoomStatus.MAINTENANCE)
                .filter(item -> roomStaffRepository.countByRoomId(item.getId()) == 0)
                .count();

        List<String> issues = new ArrayList<>();
        if (unassignedOpenRooms > 0) {
            issues.add(unassignedOpenRooms + " rooms have no assigned staff.");
        }
        if (activeStaff == 0) {
            issues.add("No active staff available.");
        }
        if (issues.isEmpty()) {
            issues.add("No high-level issue detected in lightweight context.");
        }

        Map<String, Object> constraints = new LinkedHashMap<>();
        for (StaffLoadConfig config : configs) {
            if (config.getRole() == null) {
                continue;
            }
            constraints.put(config.getRole().name(), Map.of(
                    "recommendedLoad", config.getRecommendedLoad(),
                    "maxLoad", config.getMaxLoad()));
        }

        Map<String, Object> context = new LinkedHashMap<>();
        context.put("staffSummary", Map.of(
                "total", staff.size(),
                "active", activeStaff,
                "byRole", roleCounts));
        context.put("roomSummary", Map.of(
                "total", rooms.size(),
                "open", openRooms,
                "maintenance", maintenanceRooms,
                "unassignedOpenRooms", unassignedOpenRooms));
        context.put("detectedIssues", issues);
        context.put("constraints", constraints);
        context.put("clientContext", extraContext);
        return context;
    }

    private String buildPrompt(String userMessage, Map<String, Object> lightweightContext) {
        StringBuilder prompt = new StringBuilder();
        prompt.append(CHATBOT_SYSTEM_PROMPT).append("\n\n");
        prompt.append("User message:\n").append(userMessage).append("\n\n");
        prompt.append("Context:\n").append(toPrettyJson(lightweightContext)).append("\n\n");
        prompt.append(
                "Return only valid JSON. If an intent applies, return {\"intent\": \"INTENT_NAME\", \"parameters\": {}} and do not return free text.");
        return prompt.toString();
    }

    private IntentRequest forceIntentFromKeywords(String userMessage, String llmMessage) {
        String user = normalizeText(userMessage);
        String llm = normalizeText(llmMessage);

        IntentType intent = detectIntentByKeyword(user);
        if (intent == IntentType.UNKNOWN) {
            intent = detectIntentByKeyword(llm);
        }

        if (intent == IntentType.UNKNOWN) {
            return null;
        }

        Map<String, Object> parameters = new LinkedHashMap<>();
        return IntentRequest.builder()
                .intent(intent)
                .parameters(parameters)
                .build();
    }

    private IntentType detectIntentByKeyword(String text) {
        if (!StringUtils.hasText(text)) {
            return IntentType.UNKNOWN;
        }

        if (text.contains("reassign")) {
            return IntentType.REASSIGN;
        }
        if (text.contains("optimiz")) {
            return IntentType.OPTIMIZE;
        }
        if (text.contains("fix")) {
            return IntentType.FIX_CRITICAL;
        }
        if (text.contains("explain")) {
            return IntentType.EXPLAIN_ASSIGNMENT;
        }
        if (text.contains("analy")) {
            return IntentType.ANALYZE_GLOBAL;
        }

        return IntentType.UNKNOWN;
    }

    private String normalizeText(String text) {
        if (!StringUtils.hasText(text)) {
            return "";
        }
        return text.toLowerCase(Locale.ROOT).trim();
    }

    private IntentRequest toIntentRequest(JsonNode node) {
        IntentType intent = parseIntent(node.path("intent").asText(null));
        Map<String, Object> parameters = extractMap(node.get("parameters"));
        return IntentRequest.builder()
                .intent(intent)
                .parameters(parameters)
                .build();
    }

    private String extractMessage(JsonNode parsedNode, String fallback) {
        if (parsedNode != null && parsedNode.hasNonNull("message")) {
            String message = parsedNode.path("message").asText("");
            if (StringUtils.hasText(message)) {
                return message.trim();
            }
        }
        return fallback;
    }

    private JsonNode parseJsonNode(String rawOutput) {
        String cleaned = stripCodeFence(rawOutput);
        try {
            return objectMapper.readTree(cleaned);
        } catch (JsonProcessingException ex) {
            return null;
        }
    }

    private String stripCodeFence(String text) {
        if (!StringUtils.hasText(text)) {
            return "";
        }

        String trimmed = text.trim();
        if (!trimmed.startsWith("```")) {
            return trimmed;
        }

        String noStart = trimmed.replaceFirst("^```[a-zA-Z]*\\s*", "");
        return noStart.replaceFirst("\\s*```$", "").trim();
    }

    private IntentType parseIntent(Object rawIntent) {
        if (rawIntent == null) {
            return IntentType.UNKNOWN;
        }

        String intentText = String.valueOf(rawIntent).trim();
        if (!StringUtils.hasText(intentText)) {
            return IntentType.UNKNOWN;
        }

        try {
            return IntentType.valueOf(intentText.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            return IntentType.UNKNOWN;
        }
    }

    private Map<String, Object> normalizeContext(Map<String, Object> context) {
        return context == null ? new LinkedHashMap<>() : new LinkedHashMap<>(context);
    }

    private Map<String, Object> extractMap(Object value) {
        if (value == null) {
            return new LinkedHashMap<>();
        }
        return objectMapper.convertValue(value, new TypeReference<>() {
        });
    }

    private boolean isConfirmation(Map<String, Object> context) {
        Object confirmed = context.get("confirmed");
        if (confirmed instanceof Boolean boolValue) {
            return boolValue;
        }
        if (confirmed != null) {
            return "true".equalsIgnoreCase(String.valueOf(confirmed));
        }
        return false;
    }

    private UUID extractStaffId(UUID hospitalId, Map<String, Object> parameters) {
        if (parameters == null) {
            return null;
        }

        Object staffIdValue = parameters.get("staffId");
        if (staffIdValue != null) {
            try {
                return UUID.fromString(String.valueOf(staffIdValue));
            } catch (IllegalArgumentException ex) {
                return null;
            }
        }

        Object staffNameValue = parameters.get("staffName");
        if (staffNameValue == null) {
            return null;
        }

        String normalized = String.valueOf(staffNameValue).trim();
        if (!StringUtils.hasText(normalized)) {
            return null;
        }

        List<Staff> staff = staffRepository.findByHospitalId(hospitalId);
        for (Staff candidate : staff) {
            String fullName = (candidate.getFirstName() + " " + candidate.getLastName()).trim();
            if (fullName.equalsIgnoreCase(normalized)) {
                return candidate.getId();
            }
        }

        return null;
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

    private String toPrettyJson(Object value) {
        try {
            return objectMapper.writerWithDefaultPrettyPrinter().writeValueAsString(value);
        } catch (JsonProcessingException ex) {
            log.warn("Unable to serialize chat context", ex);
            return String.valueOf(value);
        }
    }
}
