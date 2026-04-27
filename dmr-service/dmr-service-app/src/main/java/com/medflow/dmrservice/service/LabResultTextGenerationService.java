package com.medflow.dmrservice.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
@Slf4j
public class LabResultTextGenerationService {

    private static final String GROQ_CHAT_COMPLETIONS_URL = "https://api.groq.com/openai/v1/chat/completions";
    private static final String GENERATION_MODEL = "llama-3.3-70b-versatile";

    private final RestTemplate restTemplate;
    private final ObjectMapper objectMapper;

    @Value("${integration.groq.api-key:${GROQ_API_KEY:}}")
    private String groqApiKey;

    /**
     * Generates a concise lab result text from extracted document content.
     * Target can be "findings" or "conclusions" to keep output focused.
     */
    public String generateLabResultText(String extractedText, String target) {
        if (extractedText == null || extractedText.trim().isEmpty()) {
            throw new IllegalArgumentException("Extracted text is required for generation");
        }

        try {
            String normalizedTarget = (target == null || target.isBlank())
                    ? "findings"
                    : target.trim().toLowerCase();

            String prompt;
            if ("conclusions".equals(normalizedTarget)) {
                prompt = "Based on the following extracted lab document content, write a concise medical conclusion " +
                        "(1-3 short sentences). Focus on overall impression and abnormal highlights only. " +
                        "Use standard medical terminology.\n\n" +
                        "Extracted document content:\n" + extractedText;
            } else {
                prompt = "Based on the following extracted lab document content, generate concise key findings and test results. " +
                        "Use short bullet points or short sentences, include values and units when present, and mark abnormal items.\n\n" +
                        "Extracted document content:\n" + extractedText;
            }

            Map<String, Object> request = new HashMap<>();
            request.put("model", GENERATION_MODEL);
            request.put("temperature", 0.4);
            request.put("max_tokens", 700);

            List<Map<String, Object>> messages = new ArrayList<>();
            Map<String, Object> userMessage = new HashMap<>();
            userMessage.put("role", "user");
            userMessage.put("content", prompt);
            messages.add(userMessage);

            request.put("messages", messages);

            // Call Groq API
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            headers.setBearerAuth(groqApiKey);

            HttpEntity<Map<String, Object>> httpEntity = new HttpEntity<>(request, headers);
            ResponseEntity<String> response = restTemplate.postForEntity(
                    GROQ_CHAT_COMPLETIONS_URL,
                    httpEntity,
                    String.class
            );

            // Parse response
            JsonNode responseNode = objectMapper.readTree(response.getBody());
            String generatedText = responseNode
                    .path("choices")
                    .get(0)
                    .path("message")
                    .path("content")
                    .asText();

            log.info("X LOG: Successfully generated lab result text ({})", normalizedTarget);
            return generatedText;

        } catch (Exception e) {
            log.error("X LOG: Failed to generate lab result text: {}", e.getMessage(), e);
            throw new RuntimeException("Failed to generate lab result text: " + e.getMessage(), e);
        }
    }

    public String generateLabResultText(String extractedText) {
        return generateLabResultText(extractedText, "findings");
    }
}
