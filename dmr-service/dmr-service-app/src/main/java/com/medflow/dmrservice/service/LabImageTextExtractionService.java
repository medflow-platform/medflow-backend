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
import org.springframework.web.multipart.MultipartFile;

import java.util.ArrayList;
import java.util.Base64;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
@Slf4j
public class LabImageTextExtractionService {

    private static final String GROQ_CHAT_COMPLETIONS_URL = "https://api.groq.com/openai/v1/chat/completions";

    private final RestTemplate restTemplate;
    private final ObjectMapper objectMapper;

    @Value("${integration.groq.api-key:${GROQ_API_KEY:}}")
    private String groqApiKey;

    @Value("${integration.groq.vision-model:}")
    private String groqVisionModel;

    /**
     * Extracts text/description from a lab document image or PDF using Groq vision model.
     * Returns the extracted text content from the document.
     */
    public String extractTextFromLabImage(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("File is required for text extraction");
        }

        try {
            // Convert file to base64
            String base64Image = Base64.getEncoder().encodeToString(file.getBytes());
            String mimeType = file.getContentType() != null ? file.getContentType() : "image/jpeg";

            // Build vision prompt
            String prompt = "Extract all text and content from this lab/medical document image. " +
                    "Include test names, values, units, dates, patient info, and any other medical information visible. " +
                    "Format the output as clear, structured text that a lab technician would write. " +
                    "Be comprehensive and capture every detail.";

            // Create request to Groq vision API
            Map<String, Object> request = new HashMap<>();
            if (groqVisionModel == null || groqVisionModel.isBlank()) {
                throw new IllegalStateException("Groq vision model is not configured");
            }
            request.put("model", groqVisionModel);
            request.put("temperature", 0.2);
            request.put("max_tokens", 2000);

            List<Map<String, Object>> messages = new ArrayList<>();
            Map<String, Object> userMessage = new HashMap<>();
            userMessage.put("role", "user");

            List<Map<String, Object>> content = new ArrayList<>();

            // Add vision content
            Map<String, Object> visionContent = new HashMap<>();
            visionContent.put("type", "image_url");
            Map<String, String> imageUrl = new HashMap<>();
            imageUrl.put("url", "data:" + mimeType + ";base64," + base64Image);
            visionContent.put("image_url", imageUrl);
            content.add(visionContent);

            // Add text prompt
            Map<String, Object> textContent = new HashMap<>();
            textContent.put("type", "text");
            textContent.put("text", prompt);
            content.add(textContent);

            userMessage.put("content", content);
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
            String extractedText = responseNode
                    .path("choices")
                    .get(0)
                    .path("message")
                    .path("content")
                    .asText();

            log.info("X LOG: Successfully extracted text from lab document");
            return extractedText;

        } catch (Exception e) {
            log.error("X LOG: Failed to extract text from lab image: {}", e.getMessage(), e);
            throw new RuntimeException("Failed to extract text from lab document: " + e.getMessage(), e);
        }
    }
}
