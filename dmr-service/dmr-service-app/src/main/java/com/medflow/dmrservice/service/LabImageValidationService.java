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
public class LabImageValidationService {

    private static final String GROQ_CHAT_COMPLETIONS_URL = "https://api.groq.com/openai/v1/chat/completions";
    private static final String VALIDATION_MODEL = "llama-3.3-70b-versatile";

    private final RestTemplate restTemplate;
    private final ObjectMapper objectMapper;

    @Value("${integration.groq.api-key:${GROQ_API_KEY:}}")
    private String groqApiKey;

    /**
     * Validates if the extracted text represents a valid medical document.
     * Returns validation result with a concise reason.
     */
    public ValidationResult validateMedicalDocument(String extractedText) {
        if (extractedText == null || extractedText.trim().isEmpty()) {
            return new ValidationResult(false, "No text extracted from document");
        }

        try {
            String prompt = "Analyze this extracted lab document text and determine if it's a valid medical document " +
                    "containing legitimate medical information (test results, medical values, dates, etc).\n\n" +
                    "IMPORTANT: Respond ONLY with a JSON object on a single line with this exact format:\n" +
                    "{\"isValid\": true/false, \"reason\": \"very concise 1-2 sentence reason\"}\n\n" +
                    "Extracted text to validate:\n" + extractedText;

            Map<String, Object> request = new HashMap<>();
            request.put("model", VALIDATION_MODEL);
            request.put("temperature", 0.3);
            request.put("max_tokens", 150);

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
            String responseText = responseNode
                    .path("choices")
                    .get(0)
                    .path("message")
                    .path("content")
                    .asText();

            // Extract JSON from response (may have surrounding text)
            JsonNode validationNode = extractJsonFromResponse(responseText);
            
            boolean isValid = validationNode.path("isValid").asBoolean(false);
            String reason = validationNode.path("reason").asText("Unable to determine validity");

            log.info("X LOG: Medical document validation - Valid: {}, Reason: {}", isValid, reason);
            return new ValidationResult(isValid, reason);

        } catch (Exception e) {
            log.error("X LOG: Failed to validate medical document: {}", e.getMessage(), e);
            // Return invalid on error to be safe
            return new ValidationResult(false, "Validation failed - unable to verify");
        }
    }

    private JsonNode extractJsonFromResponse(String response) {
        try {
            // Try to find JSON object in response
            int startIdx = response.indexOf("{");
            int endIdx = response.lastIndexOf("}") + 1;
            
            if (startIdx >= 0 && endIdx > startIdx) {
                String jsonStr = response.substring(startIdx, endIdx);
                return objectMapper.readTree(jsonStr);
            }
            
            // Fallback
            return objectMapper.readTree(response);
        } catch (Exception e) {
            log.warn("Failed to parse validation response JSON: {}", e.getMessage());
            return objectMapper.createObjectNode();
        }
    }

    public static class ValidationResult {
        public boolean isValid;
        public String reason;

        public ValidationResult(boolean isValid, String reason) {
            this.isValid = isValid;
            this.reason = reason;
        }

        public boolean isValid() {
            return isValid;
        }

        public String getReason() {
            return reason;
        }
    }
}
