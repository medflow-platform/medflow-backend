package com.medflow.hospitalservice.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.medflow.hospitalservice.dto.chat.ChatContextDTO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.reactive.function.client.WebClient;

import jakarta.annotation.PostConstruct;
import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
@RequiredArgsConstructor
@Slf4j
public class LlmActionDecisionService {

    private static final Set<String> ALLOWED_ACTIONS = Set.of(
            "analyze_assignments",
            "fix_overload",
            "get_all_staff",
            "get_all_doctors",
            "get_all_nurses",
            "get_staff_info",
            "get_room_issues");

    private static final Pattern JSON_BLOCK_PATTERN = Pattern.compile("```(?:json)?\\s*(\\{.*?})\\s*```",
            Pattern.DOTALL);

    private final WebClient webClient;
    private final ObjectMapper objectMapper;

    @Value("${llm.chat-decision.endpoint:${llm.intent.endpoint:}}")
    private String llmChatDecisionEndpoint;

    @Value("${llm.chat-decision.timeout-ms:${llm.intent.timeout-ms:7000}}")
    private long llmChatDecisionTimeoutMs;

    @Value("${llm.chat-response.endpoint:}")
    private String llmChatResponseEndpoint;

    @Value("${llm.chat-response.timeout-ms:7000}")
    private long llmChatResponseTimeoutMs;

    @PostConstruct
    public void init() {
        if (StringUtils.hasText(llmChatDecisionEndpoint)) {
            log.info("LLM Decision Endpoint: {}", llmChatDecisionEndpoint);
        } else {
            log.warn("LLM chat decision endpoint is not configured.");
        }
    }

    @SuppressWarnings("unchecked")
    public LlmDecision decide(String userMessage, ChatContextDTO context, Map<String, Object> memory) {
        if (!StringUtils.hasText(llmChatDecisionEndpoint)) {
            log.warn("LLM failed, using fallback for message: {}", userMessage);
            log.warn("LLM chat decision endpoint is not configured. Falling back to contextual assistant reply.");
            return LlmDecision.direct(generateFallbackWithLlm(userMessage, context));
        }

        try {
            String prompt = buildDecisionPrompt(userMessage, context, memory);

            Map<String, Object> payload = new LinkedHashMap<>();
            payload.put("model", "llama3");
            payload.put("stream", false);

            List<Map<String, String>> messages = new ArrayList<>();
            messages.add(Map.of("role", "system", "content",
                    "You are a hospital assistant. Decide whether to trigger an action or respond normally."));
            messages.add(Map.of("role", "user", "content", prompt));

            payload.put("messages", messages);

            Map<String, Object> raw = webClient.post()
                    .uri(llmChatDecisionEndpoint)
                    .bodyValue(payload)
                    .retrieve()
                    .bodyToMono(Map.class)
                    .timeout(Duration.ofMillis(llmChatDecisionTimeoutMs))
                    .block();

            if (raw == null || raw.isEmpty()) {
                log.warn("LLM failed, using fallback for message: {}", userMessage);
                log.warn("LLM decision endpoint returned empty response. Falling back to contextual assistant reply.");
                return LlmDecision.direct(generateFallbackWithLlm(userMessage, context));
            }

            String rawText = extractText(raw);
            LlmDecision structuredFromMap = parseMapDecision(raw, rawText);
            if (structuredFromMap.success()) {
                return structuredFromMap;
            }

            if (StringUtils.hasText(rawText)) {
                LlmDecision structuredFromText = parseTextDecision(rawText);
                if (structuredFromText.success()) {
                    return structuredFromText;
                }

                return LlmDecision.direct(rawText.trim());
            }

            return LlmDecision.direct(generateFallbackWithLlm(userMessage, context));
        } catch (Exception ex) {
            log.warn("LLM failed, using fallback for message: {}", userMessage);
            log.warn("LLM decision step failed: {}", ex.getMessage());
            return LlmDecision.direct(generateFallbackWithLlm(userMessage, context));
        }
    }

    public String generateFallbackWithLlm(String userMessage, ChatContextDTO context) {
        String response = generateFallbackViaEndpoint(
                llmChatResponseEndpoint,
                llmChatResponseTimeoutMs,
                userMessage,
                buildFallbackPrompt(userMessage, context));

        if (isUsefulFallbackResponse(response)) {
            return response.trim();
        }

        return buildMinimalDynamicFallback(userMessage, context);
    }

    private String buildFallbackPrompt(String userMessage, ChatContextDTO context) {
        StringBuilder sb = new StringBuilder();
        sb.append("You are an operational hospital assistant for MedFlow.\n\n");
        sb.append("Your role:\n");
        sb.append("- Execute hospital management actions (assignments, workload, capacity).\n\n");

        sb.append("Behavior rules:\n");
        sb.append("- If the user input matches a capability, start executing it immediately.\n");
        sb.append("- Do NOT explain what you can do. Always prefer action.\n");
        sb.append(
                "- Avoid 'I can...' phrases. Use proactive language like 'I am analyzing...', 'I am checking...', or 'Executing fix...'.\n");
        sb.append("- Only respond with text if no action is relevant or for general questions.\n\n");

        sb.append("User message:\n");
        sb.append(userMessage == null ? "" : userMessage).append("\n\n");
        sb.append("Context:\n");
        sb.append(toJsonSafe(context)).append("\n\n");
        sb.append("Return only the assistant reply.");
        return sb.toString();
    }

    @SuppressWarnings("unchecked")
    private String generateFallbackViaEndpoint(String endpoint, long timeoutMs, String userMessage, String prompt) {
        if (!StringUtils.hasText(endpoint)) {
            return null;
        }

        try {
            Map<String, Object> payload = new LinkedHashMap<>();
            payload.put("model", "llama3");
            payload.put("stream", false);

            List<Map<String, String>> messages = new ArrayList<>();
            messages.add(Map.of("role", "system", "content",
                    "You are a helpful hospital assistant. Respond naturally and clearly."));
            messages.add(Map.of("role", "user", "content", prompt));

            payload.put("messages", messages);

            Map<String, Object> raw = webClient.post()
                    .uri(endpoint)
                    .bodyValue(payload)
                    .retrieve()
                    .bodyToMono(Map.class)
                    .timeout(Duration.ofMillis(timeoutMs))
                    .block();

            return extractText(raw);
        } catch (Exception ex) {
            log.warn("LLM fallback generation failed: {}", ex.getMessage());
            return null;
        }
    }

    private boolean isUsefulFallbackResponse(String response) {
        if (!StringUtils.hasText(response)) {
            return false;
        }

        String normalized = response.trim().toLowerCase();
        if (normalized.length() < 20) {
            return false;
        }

        return !(normalized.equals("i received your request.")
                || normalized.equals("i received your request")
                || normalized.equals("i understand.")
                || normalized.equals("i understand")
                || normalized.equals("sure.")
                || normalized.equals("sure")
                || normalized.equals("okay.")
                || normalized.equals("okay"));
    }

    private String buildMinimalDynamicFallback(String userMessage, ChatContextDTO context) {
        String message = userMessage == null ? "" : userMessage.trim();
        String normalized = message.toLowerCase();

        if (!StringUtils.hasText(message)) {
            return pickOne(List.of(
                    "I am standing by to manage hospital assignments and room capacity.",
                    "Ready to analyze workload or fix overloads.",
                    "Awaiting operational commands for staffing or room allocation."));
        }

        if (containsAny(normalized, "who are you", "who", "what can you do")) {
            return "I am your MedFlow operational assistant. I execute actions for assignments, workload, and room capacity.";
        }

        if (containsAny(normalized, "analyze", "analysis")) {
            return "I am analyzing hospital assignments now...";
        }

        if (containsAny(normalized, "staff", "insight", "workload", "doctor", "nurse")) {
            return "I am retrieving staff workload insights...";
        }

        if (containsAny(normalized, "room", "capacity", "bed")) {
            return "I am checking room capacity pressure points...";
        }

        if (containsAny(normalized, "fix", "overload", "resolve")) {
            return "I am starting the overload resolution process...";
        }

        return "I am ready to execute assignment analysis, staff workload insights, and room capacity optimization.";
    }

    private boolean containsAny(String source, String... tokens) {
        for (String token : tokens) {
            if (source.contains(token)) {
                return true;
            }
        }
        return false;
    }

    private String pickOne(List<String> options) {
        if (options == null || options.isEmpty()) {
            return "I’m here to help with hospital operations. Could you share a bit more detail?";
        }

        return options.get(ThreadLocalRandom.current().nextInt(options.size()));
    }

    private String buildDecisionPrompt(String userMessage, ChatContextDTO context, Map<String, Object> memory) {
        StringBuilder sb = new StringBuilder();
        sb.append("You are an action-oriented hospital assistant.\\n\\n");
        sb.append("Available backend actions:\\n");
        sb.append("- analyze_assignments\\n");
        sb.append("- fix_overload\\n");
        sb.append("- get_all_staff\\n");
        sb.append("- get_all_doctors\\n");
        sb.append("- get_all_nurses\\n");
        sb.append("- get_staff_info\\n");
        sb.append("- get_room_issues\\n\\n");

        sb.append("Decision policy:\\n");
        sb.append(
                "- If the user input matches an available capability (even if short or vague), you MUST trigger the corresponding action instead of describing it.\\n");
        sb.append("- Do NOT explain what you can do if an action is available. Always prefer triggering an action.\\n");
        sb.append("- For vague inputs, infer the action:\\n");
        sb.append("  * 'analyze' -> analyze_assignments\\n");
        sb.append("  * 'room capacity' -> get_room_issues\\n");
        sb.append("  * 'fix it' -> fix_overload\\n");
        sb.append("  * 'all staff' -> get_all_staff\\n");
        sb.append("  * 'all doctors' -> get_all_doctors\\n");
        sb.append("  * 'all nurses' -> get_all_nurses\\n");
        sb.append("  * 'staff insights' -> get_staff_info\\n");
        sb.append("- Do NOT say 'I can...' or describe capabilities. Be action-oriented.\\n");
        sb.append("- If an action is required, return JSON only:\\n");
        sb.append("{\"action\":\"<action_name>\",\"parameters\":{}}\\n");
        sb.append(
                "- Only respond with text if no relevant action exists or the user asks a general question (e.g., 'who are you').\\n");
        sb.append("- Never invent action names outside the available list.\\n\\n");

        sb.append("Examples:\\n");
        sb.append("User: \"analyze\" -> {\"action\":\"analyze_assignments\"}\\n");
        sb.append("User: \"room capacity\" -> {\"action\":\"get_room_issues\"}\\n");
        sb.append("User: \"fix it\" -> {\"action\":\"fix_overload\"}\\n");
        sb.append("User: \"show all staff\" -> {\"action\":\"get_all_staff\"}\\n");
        sb.append("User: \"list doctors\" -> {\"action\":\"get_all_doctors\"}\\n");
        sb.append("User: \"list nurses\" -> {\"action\":\"get_all_nurses\"}\\n");
        sb.append("User: \"staff insights\" -> {\"action\":\"get_staff_info\"}\\n\\n");

        sb.append("User message:\\n").append(userMessage == null ? "" : userMessage).append("\\n\\n");
        sb.append("Context JSON:\\n").append(toJsonSafe(context)).append("\\n\\n");
        sb.append("Conversation memory JSON:\\n").append(toJsonSafe(memory == null ? Map.of() : memory)).append("\\n");

        return sb.toString();
    }

    @SuppressWarnings("unchecked")
    private LlmDecision parseMapDecision(Map<String, Object> raw, String rawText) {
        Object actionObj = raw.get("action");
        if (actionObj instanceof String action && StringUtils.hasText(action)) {
            String normalizedAction = action.trim();
            if (!ALLOWED_ACTIONS.contains(normalizedAction)) {
                return LlmDecision.direct(StringUtils.hasText(rawText)
                        ? rawText
                        : "I can help with assignment analysis, overload fixes, staff lists, staff info, or room issues.");
            }

            Object parametersObj = raw.get("parameters");
            Map<String, Object> parameters = parametersObj instanceof Map<?, ?>
                    ? (Map<String, Object>) parametersObj
                    : Map.of();
            return LlmDecision.action(normalizedAction, parameters, rawText);
        }

        return LlmDecision.failure();
    }

    private LlmDecision parseTextDecision(String rawText) {
        try {
            String candidate = extractJsonCandidate(rawText);
            if (!StringUtils.hasText(candidate)) {
                return LlmDecision.failure();
            }

            JsonNode root = objectMapper.readTree(candidate);
            JsonNode actionNode = root.get("action");
            if (actionNode == null || !actionNode.isTextual()) {
                return LlmDecision.failure();
            }

            String action = actionNode.asText();
            if (!ALLOWED_ACTIONS.contains(action)) {
                return LlmDecision.direct(rawText);
            }

            JsonNode parametersNode = root.get("parameters");
            Map<String, Object> parameters = parametersNode == null || !parametersNode.isObject()
                    ? Map.of()
                    : objectMapper.convertValue(parametersNode, Map.class);

            return LlmDecision.action(action, parameters, rawText);
        } catch (Exception ex) {
            return LlmDecision.failure();
        }
    }

    private String extractText(Map<String, Object> llmRaw) {
        if (llmRaw == null)
            return null;

        // Try Ollama format: message.content
        Object messageObj = llmRaw.get("message");
        if (messageObj instanceof Map<?, ?> msgMap) {
            Object content = msgMap.get("content");
            if (content instanceof String text && StringUtils.hasText(text)) {
                return text;
            }
        }

        Object message = llmRaw.get("message");
        if (message instanceof String text && StringUtils.hasText(text)) {
            return text;
        }

        Object text = llmRaw.get("text");
        if (text instanceof String value && StringUtils.hasText(value)) {
            return value;
        }

        Object output = llmRaw.get("output");
        if (output instanceof String value && StringUtils.hasText(value)) {
            return value;
        }

        Object choices = llmRaw.get("choices");
        if (choices instanceof List<?> choiceList && !choiceList.isEmpty()) {
            Object first = choiceList.get(0);
            if (first instanceof Map<?, ?> firstMap) {
                Object content = firstMap.get("text");
                if (content instanceof String value && StringUtils.hasText(value)) {
                    return value;
                }
            }
        }

        return null;
    }

    private String extractJsonCandidate(String text) {
        if (!StringUtils.hasText(text)) {
            return null;
        }

        Matcher blockMatcher = JSON_BLOCK_PATTERN.matcher(text);
        if (blockMatcher.find()) {
            return blockMatcher.group(1).trim();
        }

        int start = text.indexOf('{');
        int end = text.lastIndexOf('}');
        if (start >= 0 && end > start) {
            return text.substring(start, end + 1).trim();
        }

        return null;
    }

    private String toJsonSafe(Object value) {
        try {
            return objectMapper.writerWithDefaultPrettyPrinter().writeValueAsString(value);
        } catch (Exception ex) {
            return String.valueOf(value);
        }
    }

    public record LlmDecision(boolean success, String action, Map<String, Object> parameters, String message) {
        public static LlmDecision action(String action, Map<String, Object> parameters, String message) {
            return new LlmDecision(true, action, parameters == null ? Map.of() : parameters, message);
        }

        public static LlmDecision direct(String message) {
            return new LlmDecision(true, null, Map.of(), message);
        }

        public static LlmDecision failure() {
            return new LlmDecision(false, null, Map.of(), null);
        }

        public boolean hasAction() {
            return StringUtils.hasText(action);
        }
    }
}
