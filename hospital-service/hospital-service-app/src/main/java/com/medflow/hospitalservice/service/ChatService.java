package com.medflow.hospitalservice.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.medflow.hospitalservice.dto.chat.ChatContextDTO;
import com.medflow.hospitalservice.dto.chat.ChatRequestDTO;
import com.medflow.hospitalservice.dto.chat.ChatResponseDTO;
import com.medflow.hospitalservice.security.JwtClaimsExtractor;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class ChatService {

    private static final Set<String> ALLOWED_ACTIONS = Set.of(
        "analyze_assignments",
        "fix_overload",
        "get_staff_info",
        "get_room_issues");

    private final OpenAiService openAiService;
    private final ChatActionDispatcher chatActionDispatcher;
    private final ChatResponseFormatterService chatResponseFormatterService;
    private final ChatConversationMemoryService chatConversationMemoryService;
    private final JwtClaimsExtractor jwtClaimsExtractor;
    private final ObjectMapper objectMapper;

    public ChatResponseDTO handleChat(ChatRequestDTO request) {
        ChatContextDTO context = request.getContext() == null ? new ChatContextDTO() : request.getContext();
        UUID hospitalId = resolveHospitalId(context);
        String userMessage = request.getMessage();
        String memoryKey = resolveMemoryKey(hospitalId);
        ChatConversationMemoryService.ConversationState memoryState = chatConversationMemoryService.getState(memoryKey);

        log.info("Processing chat for hospitalId={}: {}", hospitalId, userMessage);

        List<Map<String, Object>> messages = new ArrayList<>();
        messages.add(Map.of("role", "system", "content", 
            "You are a hospital management assistant for MedFlow. " +
            "Do not use markdown formatting, tables, or special characters like | or **. " +
            "Always return clean, plain text with bullet points and clear sections. " +
            "Never include internal IDs (UUIDs, database IDs, etc.) in responses. Only show user-friendly information. " +
            "Use clear section titles and short readable lines for ease of scan."));
        messages.add(Map.of("role", "user", "content", userMessage));

        Map<String, Object> openAiResponse = openAiService.callOpenAi(messages, ChatTools.getAvailableTools());
        
        List<Map<String, Object>> choices = (List<Map<String, Object>>) openAiResponse.get("choices");
        if (choices == null || choices.isEmpty()) {
            return buildFallbackResponse("I'm sorry, I encountered an error communicating with the AI service.", context);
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

            ChatResponseDTO actionResult = chatActionDispatcher.dispatch(actionName, hospitalId, context, entities);

            // G: Send tool result back to OpenAI for final response
            messages.add(message); // Add the assistant's tool call message
            messages.add(Map.of(
                "role", "tool",
                "tool_call_id", callId,
                "name", actionName,
                "content", toJson(actionResult.getData())
            ));

            Map<String, Object> finalResponse = openAiService.callOpenAi(messages, null);
            List<Map<String, Object>> finalChoices = (List<Map<String, Object>>) finalResponse.get("choices");
            if (finalChoices != null && !finalChoices.isEmpty()) {
                Map<String, Object> finalMsg = (Map<String, Object>) finalChoices.get(0).get("message");
                String naturalMessage = (String) finalMsg.get("content");
                if (naturalMessage != null) {
                    naturalMessage = naturalMessage.replaceAll("[a-fA-F0-9]{8}-[a-fA-F0-9]{4}-[a-fA-F0-9]{4}-[a-fA-F0-9]{4}-[a-fA-F0-9]{12}", "");
                }
                actionResult.setMessage(naturalMessage);
            }

            chatConversationMemoryService.putState(memoryKey, actionName, actionResult.getData());
            return actionResult;
        }

        // H: Set final response message for direct reply
        String assistantText = (String) message.get("content");
        if (assistantText != null) {
            assistantText = assistantText.replaceAll("[a-fA-F0-9]{8}-[a-fA-F0-9]{4}-[a-fA-F0-9]{4}-[a-fA-F0-9]{4}-[a-fA-F0-9]{12}", "");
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

    private Map<String, Object> buildMemorySnapshot(ChatConversationMemoryService.ConversationState memoryState) {
        if (memoryState == null) {
            return Map.of();
        }

        Map<String, Object> memory = new LinkedHashMap<>();
        memory.put("lastAction", memoryState.getLastIntent());
        memory.put("lastData", memoryState.getLastData() == null ? Map.of() : memoryState.getLastData());
        return memory;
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
