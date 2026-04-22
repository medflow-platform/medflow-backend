package com.medflow.hospitalservice.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.medflow.hospitalservice.dto.chat.ChatContextDTO;
import com.medflow.hospitalservice.dto.chat.ChatRequestDTO;
import com.medflow.hospitalservice.dto.chat.ChatResponseDTO;
import com.medflow.hospitalservice.repository.StaffRepository;
import com.medflow.hospitalservice.security.JwtClaimsExtractor;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
@RequiredArgsConstructor
@Slf4j
public class ChatService {

    private static final Pattern EMAIL_PATTERN = Pattern.compile("[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}");
    private static final Pattern UUID_PATTERN = Pattern
            .compile("[a-fA-F0-9]{8}-[a-fA-F0-9]{4}-[a-fA-F0-9]{4}-[a-fA-F0-9]{4}-[a-fA-F0-9]{12}");

    private static final Set<String> ALLOWED_ACTIONS = Set.of(
            "analyze_assignments",
            "fix_overload",
            "get_all_staff",
            "get_all_doctors",
            "get_all_nurses",
            "get_staff_info",
            "get_room_issues");

    private final OpenAiService openAiService;
    private final ChatActionDispatcher chatActionDispatcher;
    private final ChatResponseFormatterService chatResponseFormatterService;
    private final ChatConversationMemoryService chatConversationMemoryService;
    private final ChatMemoryService chatMemoryService;
    private final StaffRepository staffRepository;
    private final JwtClaimsExtractor jwtClaimsExtractor;
    private final ObjectMapper objectMapper;

    public ChatResponseDTO handleChat(ChatRequestDTO request) {
        ChatContextDTO context = request.getContext() == null ? new ChatContextDTO() : request.getContext();
        UUID hospitalId = resolveHospitalId(context);
        String userMessage = request.getMessage();
        String memoryKey = resolveMemoryKey(hospitalId);
        String memoryUserId = resolveMemoryUserId(hospitalId);
        ChatConversationMemoryService.ConversationState memoryState = chatConversationMemoryService.getState(memoryKey);
        Map<String, Object> memory = chatMemoryService.get(memoryUserId);
        log.info("Memory loaded: {}", memory);

        log.info("Processing chat for hospitalId={}: {}", hospitalId, userMessage);

        List<Map<String, Object>> messages = new ArrayList<>();
        messages.add(Map.of("role", "system", "content",
                "You are a hospital management assistant for MedFlow. " +
                        "Do not use markdown formatting, tables, or special characters like | or **. " +
                        "Always return clean, plain text with bullet points and clear sections. " +
                        "Never include internal IDs (UUIDs, database IDs, etc.) in responses. Only show user-friendly information. "
                        +
                        "Use clear section titles and short readable lines for ease of scan. " +
                        "Resolve pronouns like 'his', 'her', or 'that staff member' using the provided context."));

        String memoryContextPrompt = buildMemoryContextPrompt(memory);
        if (StringUtils.hasText(memoryContextPrompt)) {
            log.info("Injecting memory into prompt: {}", memory);
            messages.add(0, Map.of(
                    "role", "system",
                    "content", memoryContextPrompt));
        }

        Map<String, Object> memorySnapshot = buildMemorySnapshot(memoryState);
        if (!memorySnapshot.isEmpty()) {
            messages.add(Map.of(
                    "role",
                    "system",
                    "content",
                    "Conversation memory: " + toJson(memorySnapshot) +
                            ". If the previous turn asked for staff clarification and the user now provides an email or staff ID, "
                            +
                            "resolve that person directly with get_staff_info. If memory indicates pendingClarification=true, "
                            +
                            "always prefer extracting email or UUID from the latest user text and pass it as email or staffId. "
                            +
                            "Keep the reply short and helpful."));
        }
        messages.add(Map.of("role", "user", "content", userMessage));

        Map<String, Object> openAiResponse = openAiService.callOpenAi(messages, ChatTools.getAvailableTools());

        List<Map<String, Object>> choices = (List<Map<String, Object>>) openAiResponse.get("choices");
        if (choices == null || choices.isEmpty()) {
            return buildFallbackResponse("I'm sorry, I encountered an error communicating with the AI service.",
                    context);
        }

        Map<String, Object> message = (Map<String, Object>) choices.get(0).get("message");
        List<Map<String, Object>> toolCalls = (List<Map<String, Object>>) message.get("tool_calls");

        if (toolCalls != null && !toolCalls.isEmpty()) {
            Map<String, Object> toolCall = toolCalls.get(0);
            String callId = (String) toolCall.get("id");
            Map<String, Object> function = (Map<String, Object>) toolCall.get("function");
            String actionName = (String) function.get("name");
            String argumentsJson = (String) function.get("arguments");

            log.info("GPT selected tool: {} with args: {}", actionName, argumentsJson);

            if (!ALLOWED_ACTIONS.contains(actionName)) {
                log.warn("Action '{}' not in ALLOWED_ACTIONS", actionName);
                return buildFallbackResponse("I'm not authorized to perform that specific action.", context);
            }

            Map<String, Object> parameters = parseArguments(argumentsJson);
            Map<String, Object> entities = new LinkedHashMap<>(parameters);
            if (context.getStaffId() != null && !entities.containsKey("staffId")) {
                entities.put("staffId", context.getStaffId().toString());
            }
            enrichStaffFollowUpEntities(actionName, userMessage, memoryState, entities);
            applyMemoryEntityFallbacks(entities, memory);

            if ("get_staff_info".equals(actionName)) {
                boolean hasStaffSelection = hasStaffSelectionArguments(entities);
                if (!hasStaffSelection) {
                    String lastStaffId = getString(memory, "lastStaffId");
                    if (StringUtils.hasText(lastStaffId)) {
                        entities.put("staffId", lastStaffId);
                    } else {
                        return buildFallbackResponse("Please specify which staff member you are referring to.",
                                context);
                    }
                }
            }

            ChatResponseDTO actionResult;
            try {
                actionResult = chatActionDispatcher.dispatch(actionName, hospitalId, context, entities);
            } catch (Exception ex) {
                log.error("Error during tool execution", ex);
                return buildToolErrorResponse(mapToolErrorMessage(ex));
            }

            Map<String, Object> nextMemory = new LinkedHashMap<>(memory);
            nextMemory.put("lastAction", actionName);
            updateMemoryEntities(nextMemory, actionName, entities, actionResult, hospitalId);
            chatMemoryService.save(memoryUserId, nextMemory);
            log.info("Memory updated: {}", nextMemory);

            if (isClarificationResponse(actionResult)) {
                chatConversationMemoryService.putState(memoryKey, actionName, actionResult.getData());
                return actionResult;
            }

            // G: Send tool result back to OpenAI for final response
            messages.add(message); // Add the assistant's tool call message
            messages.add(Map.of(
                    "role", "tool",
                    "tool_call_id", callId,
                    "name", actionName,
                    "content", toJson(actionResult.getData())));

            Map<String, Object> finalResponse = openAiService.callOpenAi(messages, null);
            List<Map<String, Object>> finalChoices = (List<Map<String, Object>>) finalResponse.get("choices");
            if (finalChoices != null && !finalChoices.isEmpty()) {
                Map<String, Object> finalMsg = (Map<String, Object>) finalChoices.get(0).get("message");
                String naturalMessage = (String) finalMsg.get("content");
                if (naturalMessage != null) {
                    naturalMessage = naturalMessage.replaceAll(
                            "[a-fA-F0-9]{8}-[a-fA-F0-9]{4}-[a-fA-F0-9]{4}-[a-fA-F0-9]{4}-[a-fA-F0-9]{12}", "");
                }
                actionResult.setMessage(naturalMessage);
            }

            chatConversationMemoryService.putState(memoryKey, actionName, actionResult.getData());
            return actionResult;
        }

        // H: Set final response message for direct reply
        String assistantText = (String) message.get("content");
        if (assistantText != null) {
            assistantText = assistantText
                    .replaceAll("[a-fA-F0-9]{8}-[a-fA-F0-9]{4}-[a-fA-F0-9]{4}-[a-fA-F0-9]{4}-[a-fA-F0-9]{12}", "");
        }
        chatConversationMemoryService.putState(memoryKey, "direct_reply", Map.of("message", assistantText));

        return ChatResponseDTO.builder()
                .message(assistantText)
                .data(Map.of("issues", List.of(), "recommendations", List.of()))
                .actions(List.of())
                .build();
    }

    private Map<String, Object> parseArguments(String json) {
        try {
            return objectMapper.readValue(json, Map.class);
        } catch (Exception e) {
            log.error("Failed to parse tool arguments: {}", json, e);
            return Map.of();
        }
    }

    private String toJson(Object obj) {
        try {
            return objectMapper.writeValueAsString(obj);
        } catch (Exception e) {
            return String.valueOf(obj);
        }
    }

    private ChatResponseDTO buildFallbackResponse(String message, ChatContextDTO context) {
        return ChatResponseDTO.builder()
                .message(message)
                .data(Map.of("issues", List.of(), "recommendations", List.of()))
                .actions(List.of())
                .build();
    }

    private String resolveMemoryKey(UUID hospitalId) {
        UUID userId = jwtClaimsExtractor.getUserId();
        if (userId != null) {
            return "user:" + userId;
        }
        return "hospital:" + hospitalId;
    }

    private String resolveMemoryUserId(UUID hospitalId) {
        UUID userId = jwtClaimsExtractor.getUserId();
        if (userId != null) {
            return userId.toString();
        }
        return "hospital-" + hospitalId;
    }

    private String buildMemoryContextPrompt(Map<String, Object> memory) {
        if (memory == null || memory.isEmpty()) {
            return null;
        }

        String lastStaffName = getString(memory, "lastStaffName");
        String lastDepartment = getString(memory, "lastDepartment");
        String lastRoomId = getString(memory, "lastRoomId");
        String lastAction = getString(memory, "lastAction");

        StringBuilder sb = new StringBuilder();
        sb.append("Context:\n");
        if (StringUtils.hasText(lastStaffName)) {
            sb.append("- Staff: ").append(lastStaffName).append("\n");
        }
        if (StringUtils.hasText(lastDepartment)) {
            sb.append("- Department: ").append(lastDepartment).append("\n");
        }
        if (StringUtils.hasText(lastRoomId)) {
            sb.append("- Room: ").append(lastRoomId).append("\n");
        }
        if (StringUtils.hasText(lastAction)) {
            sb.append("- Last action: ").append(lastAction).append("\n");
        }

        if (sb.toString().equals("Context:\n")) {
            return null;
        }

        sb.append("Use this to resolve pronouns like 'his', 'her', 'that staff member', or 'that room'.");
        return sb.toString();
    }

    private Map<String, Object> buildMemorySnapshot(ChatConversationMemoryService.ConversationState memoryState) {
        if (memoryState == null) {
            return Map.of();
        }

        Map<String, Object> memory = new LinkedHashMap<>();
        memory.put("lastAction", memoryState.getLastIntent());
        memory.put("lastData", memoryState.getLastData() == null ? Map.of() : memoryState.getLastData());
        return memory;
    }

    private boolean isClarificationResponse(ChatResponseDTO response) {
        if (response == null || response.getData() == null) {
            return false;
        }

        Object pendingClarification = response.getData().get("pendingClarification");
        return pendingClarification instanceof Boolean && (Boolean) pendingClarification;
    }

    private void applyMemoryEntityFallbacks(Map<String, Object> entities, Map<String, Object> memory) {
        if (!StringUtils.hasText(getString(entities, "staffId"))) {
            String memoryStaffId = getString(memory, "lastStaffId");
            if (StringUtils.hasText(memoryStaffId)) {
                entities.put("staffId", memoryStaffId);
            }
        }

        if (!StringUtils.hasText(getString(entities, "roomId"))) {
            String memoryRoomId = getString(memory, "lastRoomId");
            if (StringUtils.hasText(memoryRoomId)) {
                entities.put("roomId", memoryRoomId);
            }
        }
    }

    private void updateMemoryEntities(
            Map<String, Object> memory,
            String actionName,
            Map<String, Object> entities,
            ChatResponseDTO actionResult,
            UUID hospitalId) {
        resolveStaffIdForMemory(actionName, entities, actionResult, hospitalId)
                .ifPresent(staffId -> memory.put("lastStaffId", staffId));

        resolveStaffNameForMemory(actionResult)
                .ifPresent(staffName -> memory.put("lastStaffName", staffName));

        resolveDepartmentForMemory(actionResult)
                .ifPresent(department -> memory.put("lastDepartment", department));

        resolveRoomIdForMemory(entities, actionResult)
                .ifPresent(roomId -> memory.put("lastRoomId", roomId));
    }

    private boolean hasStaffSelectionArguments(Map<String, Object> entities) {
        return StringUtils.hasText(getString(entities, "staffId"))
                || StringUtils.hasText(getString(entities, "email"))
                || StringUtils.hasText(getString(entities, "firstName"))
                || StringUtils.hasText(getString(entities, "lastName"));
    }

    private Optional<String> resolveStaffIdForMemory(
            String actionName,
            Map<String, Object> entities,
            ChatResponseDTO actionResult,
            UUID hospitalId) {
        if (!"get_staff_info".equals(actionName)) {
            return Optional.empty();
        }

        String explicitStaffId = getString(entities, "staffId");
        if (StringUtils.hasText(explicitStaffId)) {
            return Optional.of(explicitStaffId);
        }

        String email = getString(entities, "email");
        if (StringUtils.hasText(email)) {
            return staffRepository.findByEmailAndHospitalId(email, hospitalId)
                    .map(staff -> staff.getId().toString());
        }

        if (actionResult != null && actionResult.getData() != null) {
            Object rawStaff = actionResult.getData().get("staff");
            if (rawStaff instanceof Map<?, ?> staffMap) {
                Object emailObj = staffMap.get("email");
                String staffEmail = emailObj == null ? null : String.valueOf(emailObj);
                if (StringUtils.hasText(staffEmail)) {
                    return staffRepository.findByEmailAndHospitalId(staffEmail, hospitalId)
                            .map(staff -> staff.getId().toString());
                }
            }
        }

        return Optional.empty();
    }

    private Optional<String> resolveStaffNameForMemory(ChatResponseDTO actionResult) {
        if (actionResult == null || actionResult.getData() == null) {
            return Optional.empty();
        }

        Object rawStaff = actionResult.getData().get("staff");
        if (rawStaff instanceof Map<?, ?> staffMap) {
            Object nameObj = staffMap.get("name");
            String staffName = nameObj == null ? null : String.valueOf(nameObj).trim();
            if (StringUtils.hasText(staffName)) {
                return Optional.of(staffName);
            }
        }

        return Optional.empty();
    }

    private Optional<String> resolveDepartmentForMemory(ChatResponseDTO actionResult) {
        if (actionResult == null || actionResult.getData() == null) {
            return Optional.empty();
        }

        Object rawStaff = actionResult.getData().get("staff");
        if (rawStaff instanceof Map<?, ?> staffMap) {
            Object departmentObj = staffMap.get("department");
            String department = departmentObj == null ? null : String.valueOf(departmentObj).trim();
            if (StringUtils.hasText(department) && !"N/A".equalsIgnoreCase(department)) {
                return Optional.of(department);
            }
        }

        return Optional.empty();
    }

    private Optional<String> resolveRoomIdForMemory(Map<String, Object> entities, ChatResponseDTO actionResult) {
        String explicitRoomId = getString(entities, "roomId");
        if (StringUtils.hasText(explicitRoomId)) {
            return Optional.of(explicitRoomId);
        }

        if (actionResult == null || actionResult.getData() == null) {
            return Optional.empty();
        }

        Object roomsObj = actionResult.getData().get("rooms");
        if (roomsObj instanceof List<?> rooms) {
            for (Object roomObj : rooms) {
                if (roomObj instanceof Map<?, ?> roomMap) {
                    Object idObj = roomMap.get("id");
                    String roomId = idObj == null ? null : String.valueOf(idObj).trim();
                    if (StringUtils.hasText(roomId)) {
                        return Optional.of(roomId);
                    }
                }
            }
        }

        return Optional.empty();
    }

    private String mapToolErrorMessage(Exception ex) {
        String raw = ex.getMessage() == null ? "" : ex.getMessage().toLowerCase();
        if (raw.contains("connection refused")) {
            return "The optimization service is currently unavailable. Please try again shortly.";
        }
        if (raw.contains("timeout")) {
            return "The system is taking longer than expected. Please retry.";
        }
        if (raw.contains("not found")) {
            return "I could not find the requested information.";
        }
        return "Something went wrong. Please try again.";
    }

    private ChatResponseDTO buildToolErrorResponse(String message) {
        return ChatResponseDTO.builder()
                .message(message)
                .data(Map.of(
                        "issues", List.of(message),
                        "recommendations", List.of("Please try again.")))
                .actions(List.of())
                .build();
    }

    private String getString(Map<String, Object> map, String key) {
        if (map == null || key == null) {
            return null;
        }
        Object value = map.get(key);
        return value == null ? null : String.valueOf(value).trim();
    }

    private void enrichStaffFollowUpEntities(
            String actionName,
            String userMessage,
            ChatConversationMemoryService.ConversationState memoryState,
            Map<String, Object> entities) {
        if (!"get_staff_info".equals(actionName)
                || !isPendingStaffClarification(memoryState)
                || !StringUtils.hasText(userMessage)) {
            return;
        }

        if (!entities.containsKey("email")) {
            String extractedEmail = extractFirstMatch(EMAIL_PATTERN, userMessage);
            if (StringUtils.hasText(extractedEmail)) {
                entities.put("email", extractedEmail);
                log.info("Clarification follow-up resolved using email: {}", extractedEmail);
                return;
            }
        }

        if (!entities.containsKey("staffId")) {
            String extractedStaffId = extractFirstMatch(UUID_PATTERN, userMessage);
            if (StringUtils.hasText(extractedStaffId)) {
                entities.put("staffId", extractedStaffId);
                log.info("Clarification follow-up resolved using staffId: {}", extractedStaffId);
            }
        }
    }

    private boolean isPendingStaffClarification(ChatConversationMemoryService.ConversationState memoryState) {
        if (memoryState == null || memoryState.getLastData() == null || memoryState.getLastIntent() == null) {
            return false;
        }

        Object pendingClarification = memoryState.getLastData().get("pendingClarification");
        return "get_staff_info".equals(memoryState.getLastIntent())
                && pendingClarification instanceof Boolean
                && (Boolean) pendingClarification;
    }

    private String extractFirstMatch(Pattern pattern, String input) {
        Matcher matcher = pattern.matcher(input);
        if (matcher.find()) {
            return matcher.group(0).trim();
        }
        return null;
    }

    private UUID resolveHospitalId(ChatContextDTO context) {
        if (context != null && context.getHospitalId() != null) {
            try {
                return UUID.fromString(String.valueOf(context.getHospitalId()));
            } catch (IllegalArgumentException ex) {
                log.warn("Invalid context hospitalId '{}', using JWT hospitalId instead", context.getHospitalId());
            }
        }

        return jwtClaimsExtractor.getRequiredHospitalId();
    }
}
