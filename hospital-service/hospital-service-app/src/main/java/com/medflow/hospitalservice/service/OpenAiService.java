package com.medflow.hospitalservice.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;

import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
@Slf4j
public class OpenAiService {

    private final WebClient webClient;
    private final ObjectMapper objectMapper;

    @Value("${groq.api-key:}")
    private String groqApiKey;

    private static final String GROQ_URL = "https://api.groq.com/openai/v1/chat/completions";

    @PostConstruct
    public void init() {
        log.info("Groq API key loaded: {}", groqApiKey != null && !groqApiKey.isBlank());
    }

    @SuppressWarnings("unchecked")
    public Map<String, Object> callOpenAi(List<Map<String, Object>> messages, List<Map<String, Object>> tools) {
        log.info("Calling Groq API (OpenAI-compatible) with {} messages and {} tools", 
                 messages.size(), (tools != null ? tools.size() : 0));

        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("model", "openai/gpt-oss-120b");
        payload.put("messages", messages);
        payload.put("temperature", 0.7);

        if (tools != null && !tools.isEmpty()) {
            payload.put("tools", tools);
            payload.put("tool_choice", "auto");
        }

        try {
            Map<String, Object> response = webClient.post()
                    .uri(GROQ_URL)
                    .header("Authorization", "Bearer " + groqApiKey)
                    .bodyValue(payload)
                    .retrieve()
                    .bodyToMono(Map.class)
                    .timeout(Duration.ofSeconds(60))
                    .block();

            if (response != null) {
                log.info("Groq response: {}", objectMapper.writeValueAsString(response));
            }

            return response != null ? response : Map.of();
        } catch (Exception e) {
            log.error("Failed to call Groq API: {}", e.getMessage(), e);
            return Map.of();
        }
    }
}
