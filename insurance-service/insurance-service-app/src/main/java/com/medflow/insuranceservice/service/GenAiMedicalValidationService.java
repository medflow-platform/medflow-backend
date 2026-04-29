package com.medflow.insuranceservice.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientResponseException;

import jakarta.annotation.PostConstruct;
import java.math.BigDecimal;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

@Service
@Slf4j
public class GenAiMedicalValidationService {

    @Value("${gemini.api.key}")
    private String apiKey;

    @Value("${gemini.api.url:https://generativelanguage.googleapis.com/v1beta/models/gemini-pro:generateContent}")
    private String apiUrl;

    private WebClient webClient;

    @PostConstruct
    public void init() {
        this.webClient = WebClient.builder()
                .baseUrl(apiUrl)
                .build();
    }

    /**
     * Asynchronously calls the Google Gemini API to validate the medical coding
     * versus the billed amount in TND.
     * Returns a CompletableFuture with an AI-generated warning string, or null if the claim looks valid.
     */
    @Async("taskExecutor")
    public CompletableFuture<String> validateMedicalTreatmentAndCostAsync(String description, String careType, BigDecimal amount) {
        if (description == null || amount == null) {
            return CompletableFuture.completedFuture(null);
        }

        String prompt = buildPrompt(description, careType, amount);

        try {
            Map<String, Object> requestBody = Map.of(
                "contents", List.of(
                    Map.of("parts", List.of(
                        Map.of("text", prompt)
                    ))
                ),
                "generationConfig", Map.of(
                    "temperature", 0.2,
                    "maxOutputTokens", 300
                )
            );

            Map<?, ?> responseBody = webClient.post()
                    .uri(uriBuilder -> uriBuilder.queryParam("key", apiKey).build())
                    .contentType(MediaType.APPLICATION_JSON)
                    .bodyValue(requestBody)
                    .retrieve()
                    .bodyToMono(Map.class)
                    .timeout(Duration.ofSeconds(10))
                    .block();

            String responseText = extractTextFromGeminiResponse(responseBody);
            log.info("Gemini AI response for '{}' at {} TND: {}", description, amount, responseText);

            return CompletableFuture.completedFuture(parseAiDecision(responseText));

        } catch (WebClientResponseException e) {
            log.warn("Gemini API returned error status {}: {}", e.getStatusCode(), e.getResponseBodyAsString());
            return CompletableFuture.completedFuture(localFallback(description, careType, amount));
        } catch (Exception e) {
            log.warn("Gemini API call failed, falling back to local heuristic. Error: {}", e.getMessage());
            return CompletableFuture.completedFuture(localFallback(description, careType, amount));
        }
    }

    /**
     * Synchronous wrapper for backward compatibility.
     * Internally delegates to async method and blocks for result with timeout.
     */
    public String validateMedicalTreatmentAndCost(String description, String careType, BigDecimal amount) {
        System.err.println("=== GENAI VALIDATION CALLED: " + description + " | " + careType + " | " + amount + " ===");
        log.error("=== GENAI VALIDATION DEBUG ===");
        log.error("Description: {}", description);
        log.error("CareType: {}", careType);
        log.error("Amount: {}", amount);
        
        try {
            String result = validateMedicalTreatmentAndCostAsync(description, careType, amount)
                    .get(12, java.util.concurrent.TimeUnit.SECONDS);
            log.info("Validation result: {}", result);
            return result;
        } catch (Exception e) {
            log.warn("Async Gemini validation failed, using local fallback: {}", e.getMessage());
            String fallbackResult = localFallback(description, careType, amount);
            log.info("Local fallback result: {}", fallbackResult);
            return fallbackResult;
        }
    }

    private String buildPrompt(String description, String careType, BigDecimal amount) {
        return String.format("""
                You are an expert medical insurance auditor in Tunisia.
                Analyze the following insurance claim and determine if there is a significant billing mismatch.
                
                Claim details:
                - Description (from doctor): "%s"
                - Care Type: %s
                - Billed Amount: %.2f TND (Tunisian Dinars)
                
                Tunisia context: Average prices (private clinic):
                - General consultation: 50–150 TND
                - Blood test / CBC panel: 30–200 TND
                - X-Ray: 60–250 TND
                - MRI: 400–1500 TND
                - Dental consultation: 80–300 TND
                - Root canal: 200–1200 TND
                - Cardiology/ECG: 100–500 TND
                - Surgery (minor): 800–5000 TND
                - Emergency: 150–800 TND
                - Optical/Eye care: 80–500 TND
                
                Instructions:
                1. Evaluate if the billed amount is significantly excessive for the described treatment (more than 3x the normal range).
                2. If the amount looks REASONABLE: respond with exactly the word "VALID" on the first line.
                3. If the amount is SIGNIFICANTLY EXCESSIVE (more than 3x normal): respond with "FLAG" on the first line, then provide ONE concise sentence.
                4. Do not add any other commentary.
                """,
                description, careType != null ? careType : "GENERAL", amount);
    }

    @SuppressWarnings("unchecked")
    private String extractTextFromGeminiResponse(Map<?, ?> body) {
        if (body == null) return "";
        try {
            List<?> candidates = (List<?>) body.get("candidates");
            if (candidates == null || candidates.isEmpty()) return "";
            Map<?, ?> firstCandidate = (Map<?, ?>) candidates.get(0);
            Map<?, ?> content = (Map<?, ?>) firstCandidate.get("content");
            List<?> parts = (List<?>) content.get("parts");
            Map<?, ?> firstPart = (Map<?, ?>) parts.get(0);
            return (String) firstPart.get("text");
        } catch (Exception e) {
            log.error("Failed to parse Gemini response structure", e);
            return "";
        }
    }

    /**
     * Parses the Gemini response. Returns null if VALID, returns the warning message if FLAG.
     * Made more lenient - only flag if clearly says FLAG.
     */
    private String parseAiDecision(String responseText) {
        if (responseText == null || responseText.isBlank()) return null;
        String trimmed = responseText.trim().toUpperCase();
        
        // Only flag if response clearly starts with FLAG
        if (trimmed.startsWith("FLAG")) {
            String reason = responseText.replaceFirst("(?i)^FLAG\\s*[:\\-]*\\s*", "").trim();
            return "Gemini AI Medical Audit: " + (reason.isEmpty() ? "Manual review recommended." : reason);
        }
        
        // Accept anything else as valid
        return null;
    }

    /**
     * Local fallback heuristic if Gemini API is unavailable.
     * Made less strict to allow more claims through.
     */
    private String localFallback(String description, String careType, BigDecimal amount) {
        log.info("=== LOCAL FALLBACK DEBUG ===");
        log.info("Checking local fallback for - Description: {}, CareType: {}, Amount: {}", description, careType, amount);
        
        double billed = amount.doubleValue();
        String desc = description.toLowerCase();

        // Only flag extremely high amounts (over 2000 TND) for any care type
        if (billed > 2000) {
            log.info("Flagging: Amount > 2000");
            return String.format("AI Fallback Alert: Amount %.2f TND is extremely high and requires manual verification.", billed);
        }
        
        // Only flag if very high amount for general care (over 500 TND)
        if ("GENERAL".equalsIgnoreCase(careType) && billed > 500) {
            log.info("Flagging: GENERAL care > 500");
            return String.format("AI Fallback Alert: %.2f TND is unusually high for general care.", billed);
        }
        
        log.info("Not flagging - passing local validation");
        // Allow all other cases
        return null;
    }
}
