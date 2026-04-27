package com.medflow.dmrservice.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.rendering.PDFRenderer;
import org.apache.pdfbox.text.PDFTextStripper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.multipart.MultipartFile;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Base64;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Service to extract medical data from lab report documents (Images or PDFs) using Groq AI models.
 * It automatically detects file types and uses the appropriate model (Vision vs Versatile Text).
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class LabImageTextExtractionService {

    private static final String GROQ_CHAT_COMPLETIONS_URL = "https://api.groq.com/openai/v1/chat/completions";

    private final RestTemplate restTemplate;
    private final ObjectMapper objectMapper;

    @Value("${integration.groq.api-key:${GROQ_API_KEY:}}")
    private String groqApiKey;

    @Value("${integration.groq.model:llama-3.3-70b-versatile}")
    private String groqTextModel;

    @Value("${integration.groq.vision-model:}")
    private String groqVisionModel;

    /**
     * Extracts text/description from a lab document image or PDF.
     * Delegates to specific handlers based on MIME type.
     */
    public String extractTextFromLabImage(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("File is required for text extraction");
        }

        String contentType = file.getContentType();
        log.info("X LOG: Processing lab document of type: {}", contentType);

        if (contentType != null && contentType.equalsIgnoreCase("application/pdf")) {
            return processPdfFile(file);
        } else {
            return processImageFile(file);
        }
    }

    private String processPdfFile(MultipartFile file) {
        try (PDDocument document = Loader.loadPDF(file.getBytes())) {
            // 1. Try text extraction first (Faster and cheaper for digital PDFs)
            PDFTextStripper stripper = new PDFTextStripper();
            String extractedText = stripper.getText(document);

            // If we found significant text, use the versatile text model
            if (extractedText != null && extractedText.trim().length() > 200) {
                log.info("X LOG: PDF contains sufficient text ({} chars), using versatile text model: {}", 
                        extractedText.length(), groqTextModel);
                return callGroqApi(extractedText, groqTextModel, null, null);
            }

            // 2. If text is empty or too short (scanned PDF), render first page to image and use vision model
            log.info("X LOG: PDF seems scanned or has little text, rendering first page to image for vision analysis");
            PDFRenderer renderer = new PDFRenderer(document);
            BufferedImage image = renderer.renderImageWithDPI(0, 300); // 300 DPI for high quality OCR
            
            try (ByteArrayOutputStream baos = new ByteArrayOutputStream()) {
                ImageIO.write(image, "png", baos);
                byte[] imageBytes = baos.toByteArray();
                String base64Image = Base64.getEncoder().encodeToString(imageBytes);
                return callGroqApi(null, groqVisionModel, base64Image, "image/png");
            }
        } catch (IOException e) {
            log.error("X LOG: Failed to process PDF file: {}", e.getMessage());
            throw new RuntimeException("Error processing PDF document: " + e.getMessage(), e);
        }
    }

    private String processImageFile(MultipartFile file) {
        try {
            log.info("X LOG: Processing image file with vision model: {}", groqVisionModel);
            String base64Image = Base64.getEncoder().encodeToString(file.getBytes());
            String mimeType = file.getContentType() != null ? file.getContentType() : "image/jpeg";
            return callGroqApi(null, groqVisionModel, base64Image, mimeType);
        } catch (IOException e) {
            log.error("X LOG: Failed to read image file: {}", e.getMessage());
            throw new RuntimeException("Failed to read image file: " + e.getMessage(), e);
        }
    }

    private String callGroqApi(String textContent, String model, String base64Image, String mimeType) {
        try {
            if (model == null || model.isBlank()) {
                throw new IllegalStateException("Groq model is not configured for this operation");
            }

            String systemPrompt = "Extract all medical text and content from this lab report. " +
                    "Include test names, values, units, reference ranges, dates, patient info, and any clinical notes. " +
                    "Format the output as clear, structured text that a laboratory specialist would provide. " +
                    "Be comprehensive and preserve every detail. Do not hallucinate values.";

            Map<String, Object> request = new HashMap<>();
            request.put("model", model);
            request.put("temperature", 0.1); // Low temperature for factual extraction
            request.put("max_tokens", 4096);

            List<Map<String, Object>> messages = new ArrayList<>();
            Map<String, Object> userMessage = new HashMap<>();
            userMessage.put("role", "user");

            List<Map<String, Object>> contentList = new ArrayList<>();

            // If image is provided, add it to the message (Vision Mode)
            if (base64Image != null) {
                Map<String, Object> visionContent = new HashMap<>();
                visionContent.put("type", "image_url");
                Map<String, String> imageUrl = new HashMap<>();
                imageUrl.put("url", "data:" + mimeType + ";base64," + base64Image);
                visionContent.put("image_url", imageUrl);
                contentList.add(visionContent);
            }

            // Add the text part (Prompt or Extracted PDF text)
            Map<String, Object> textPart = new HashMap<>();
            textPart.put("type", "text");
            String fullPrompt = textContent != null ? 
                    "Here is the text extracted from a lab report PDF. Please structure and clean it up into a professional report:\n\n" + textContent : 
                    systemPrompt;
            textPart.put("text", fullPrompt);
            contentList.add(textPart);

            userMessage.put("content", contentList);
            messages.add(userMessage);
            request.put("messages", messages);

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            headers.setBearerAuth(groqApiKey);

            HttpEntity<Map<String, Object>> httpEntity = new HttpEntity<>(request, headers);
            ResponseEntity<String> response = restTemplate.postForEntity(
                    GROQ_CHAT_COMPLETIONS_URL,
                    httpEntity,
                    String.class
            );

            JsonNode responseNode = objectMapper.readTree(response.getBody());
            String resultText = responseNode
                    .path("choices")
                    .get(0)
                    .path("message")
                    .path("content")
                    .asText();

            log.info("X LOG: Successfully processed lab document with model: {}", model);
            return resultText;

        } catch (Exception e) {
            log.error("X LOG: Groq API call failed: {}", e.getMessage(), e);
            throw new RuntimeException("AI document extraction failed: " + e.getMessage(), e);
        }
    }
}
