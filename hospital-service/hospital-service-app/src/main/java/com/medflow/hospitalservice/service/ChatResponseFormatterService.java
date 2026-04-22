package com.medflow.hospitalservice.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.medflow.hospitalservice.dto.chat.ChatContextDTO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.reactive.function.client.WebClient;

import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@Service
@RequiredArgsConstructor
@Slf4j
public class ChatResponseFormatterService {

    private final WebClient webClient;
    private final ObjectMapper objectMapper;

    @Value("${llm.response-formatter.endpoint:}")
    private String llmResponseFormatterEndpoint;

    @Value("${llm.response-formatter.timeout-ms:8000}")
    private long llmResponseFormatterTimeoutMs;

    @SuppressWarnings("unchecked")
    public String formatResponse(String intent, Map<String, Object> rawData, ChatContextDTO context, String fallbackMessage) {
        Map<String, Object> structuredData = sanitizeMap(rawData);

        if (StringUtils.hasText(llmResponseFormatterEndpoint)) {
            try {
                String prompt = buildPrompt(intent, structuredData, context);

                Map<String, Object> payload = new LinkedHashMap<>();
                payload.put("prompt", prompt);
                payload.put("intent", intent);
                payload.put("data", structuredData);
                payload.put("context", context);

                Map<String, Object> llmRaw = webClient.post()
                        .uri(llmResponseFormatterEndpoint)
                        .bodyValue(payload)
                        .retrieve()
                        .bodyToMono(Map.class)
                        .timeout(Duration.ofMillis(llmResponseFormatterTimeoutMs))
                        .block();

                String llmText = extractText(llmRaw);
                if (StringUtils.hasText(llmText)) {
                    return llmText.trim();
                }
            } catch (Exception ex) {
                log.warn("LLM response formatter failed, using fallback formatter: {}", ex.getMessage());
            }
        }

        return buildFallbackMessage(intent, structuredData, fallbackMessage);
    }

    private String buildPrompt(String intent, Map<String, Object> rawData, ChatContextDTO context) {
        StringBuilder sb = new StringBuilder();
        sb.append("You are an action-oriented AI assistant for hospital operations in MedFlow.\n");
        sb.append("Task: transform backend-computed data into a clear, professional, and operational response.\n\n");
        sb.append("Hard rules:\n");
        sb.append("1) Do NOT perform business logic or make new decisions.\n");
        sb.append("2) Do NOT invent facts or numbers. Use only provided data.\n");
        sb.append("3) Do NOT say 'I can...' or describe your capabilities. Be action-oriented and proactive.\n");
        sb.append("4) Use language like 'I have analyzed...', 'I am checking...', 'The fix has been applied...'.\n");
        sb.append("5) Explain WHY each problem happens (capacity, workload, coverage, constraint mismatch).\n");
        sb.append("6) Prioritize critical issues first.\n");
        sb.append("7) Use concise, structured sections with bullets and emojis.\n");
        sb.append("8) Include actionable next steps from provided recommendations/actions.\n\n");

        sb.append("Style requirements:\n");
        sb.append("- Start with a one-line summary of THE ACTION YOU JUST PERFORMED and its result.\n");
        sb.append("- Use section headers like '⚠️ Issues' and '💡 Recommendations'.\n");
        sb.append("- Keep response human-friendly, operational, and insightful.\n");
        sb.append("- Keep it concise but informative.\n\n");

        sb.append("Intent: ").append(intent).append("\n");
        sb.append("Context JSON:\n").append(toJsonSafe(context)).append("\n\n");
        sb.append("Raw data JSON:\n").append(toJsonSafe(rawData)).append("\n\n");
        sb.append("Now produce the final operational response text only.");

        return sb.toString();
    }

    private String extractText(Map<String, Object> llmRaw) {
        if (llmRaw == null || llmRaw.isEmpty()) {
            return null;
        }

        Object message = llmRaw.get("message");
        if (message instanceof String && StringUtils.hasText((String) message)) {
            return (String) message;
        }

        Object text = llmRaw.get("text");
        if (text instanceof String && StringUtils.hasText((String) text)) {
            return (String) text;
        }

        Object output = llmRaw.get("output");
        if (output instanceof String && StringUtils.hasText((String) output)) {
            return (String) output;
        }

        Object choices = llmRaw.get("choices");
        if (choices instanceof List<?> choiceList && !choiceList.isEmpty()) {
            Object first = choiceList.get(0);
            if (first instanceof Map<?, ?> firstMap) {
                Object content = firstMap.get("text");
                if (content instanceof String && StringUtils.hasText((String) content)) {
                    return (String) content;
                }
            }
        }

        return null;
    }

    private String buildFallbackMessage(String intent, Map<String, Object> rawData, String fallbackMessage) {
        List<String> issueLines = flattenAsTextList(rawData == null ? null : rawData.get("issues"));
        List<String> recommendationLines = flattenAsTextList(rawData == null ? null : rawData.get("recommendations"));

        StringBuilder sb = new StringBuilder();

        String summary = StringUtils.hasText(fallbackMessage)
                ? fallbackMessage
                : String.format(Locale.ROOT, "Here is the %s result.", friendlyIntent(intent));

        sb.append(summary.trim());

        if (!issueLines.isEmpty()) {
            sb.append("\n\n⚠️ Issues\n");
            for (String issue : issueLines) {
                sb.append("- ").append(issue).append(" ")
                        .append(explainWhy(issue))
                        .append("\n");
            }
        }

        if (!recommendationLines.isEmpty()) {
            sb.append("\n💡 Recommendations\n");
            for (String recommendation : recommendationLines) {
                sb.append("- ").append(recommendation).append("\n");
            }
        }

        if (issueLines.isEmpty() && recommendationLines.isEmpty()) {
            sb.append("\n\n✅ No critical issues were provided in this response.");
        }

        return sb.toString().trim();
    }

    private String friendlyIntent(String intent) {
        if (!StringUtils.hasText(intent)) {
            return "chat";
        }
        return intent.replace('_', ' ');
    }

    @SuppressWarnings("unchecked")
    private List<String> flattenAsTextList(Object value) {
        List<String> result = new ArrayList<>();
        if (value == null) {
            return result;
        }

        if (value instanceof List<?> list) {
            for (Object item : list) {
                if (item == null) {
                    continue;
                }
                if (item instanceof String s) {
                    if (StringUtils.hasText(s)) {
                        result.add(s.trim());
                    }
                } else if (item instanceof Map<?, ?> map) {
                    String asLine = mapToIssueLine((Map<String, Object>) map);
                    if (StringUtils.hasText(asLine)) {
                        result.add(asLine);
                    }
                } else {
                    result.add(String.valueOf(item));
                }
            }
            return result;
        }

        if (value instanceof String s && StringUtils.hasText(s)) {
            result.add(s.trim());
            return result;
        }

        if (value instanceof Map<?, ?> map) {
            String asLine = mapToIssueLine((Map<String, Object>) map);
            if (StringUtils.hasText(asLine)) {
                result.add(asLine);
            }
            return result;
        }

        result.add(String.valueOf(value));
        return result;
    }

    private String mapToIssueLine(Map<String, Object> map) {
        if (map == null || map.isEmpty()) {
            return "";
        }

        if (map.containsKey("what")) {
            Object where = map.get("where");
            Object what = map.get("what");
            Object current = map.get("currentValue");
            Object expected = map.get("expectedValue");
            return String.format(Locale.ROOT,
                    "%s (%s; current: %s, expected: %s)",
                    String.valueOf(what),
                    String.valueOf(where),
                    String.valueOf(current),
                    String.valueOf(expected));
        }

        if (map.containsKey("message")) {
            return String.valueOf(map.get("message"));
        }

        if (map.containsKey("action") && map.containsKey("benefit")) {
            return String.format(Locale.ROOT, "%s (%s)", map.get("action"), map.get("benefit"));
        }

        return toJsonSafe(map);
    }

    private String explainWhy(String issue) {
        String normalized = issue == null ? "" : issue.toLowerCase(Locale.ROOT);

        if (normalized.contains("capacity") || normalized.contains("exceeds")) {
            return "(this indicates demand is above room limits, which can degrade care quality).";
        }
        if (normalized.contains("overload") || normalized.contains("workload")) {
            return "(this indicates staff are assigned beyond safe operational capacity).";
        }
        if (normalized.contains("nurse") || normalized.contains("coverage")) {
            return "(this indicates coverage constraints are unmet, increasing patient risk).";
        }
        if (normalized.contains("department")) {
            return "(this indicates a department mismatch that can slow coordination).";
        }

        return "(this indicates a constraint violation in the current assignment plan).";
    }

    private String toJsonSafe(Object value) {
        try {
            return objectMapper.writerWithDefaultPrettyPrinter().writeValueAsString(value);
        } catch (JsonProcessingException e) {
            return String.valueOf(value);
        }
    }

    private Map<String, Object> sanitizeMap(Map<String, Object> rawData) {
        if (rawData == null) {
            return Map.of();
        }

        Object sanitized = sanitizeForLlm(rawData);
        if (sanitized instanceof Map<?, ?> map) {
            @SuppressWarnings("unchecked")
            Map<String, Object> typed = (Map<String, Object>) map;
            return typed;
        }

        return Map.of("data", sanitized);
    }

    private Object sanitizeForLlm(Object value) {
        if (value == null || value instanceof String || value instanceof Number || value instanceof Boolean) {
            return value;
        }

        if (value instanceof Map<?, ?> map) {
            Map<String, Object> out = new LinkedHashMap<>();
            for (Map.Entry<?, ?> entry : map.entrySet()) {
                out.put(String.valueOf(entry.getKey()), sanitizeForLlm(entry.getValue()));
            }
            return out;
        }

        if (value instanceof List<?> list) {
            List<Object> out = new ArrayList<>();
            for (Object item : list) {
                out.add(sanitizeForLlm(item));
            }
            return out;
        }

        return objectMapper.convertValue(value, Object.class);
    }
}
