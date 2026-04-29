package com.medflow.insuranceservice.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@Service
@Slf4j
public class GenAiMedicalValidationService {

    @Value("${gemini.api.key}")
    private String apiKey;

    @Value("${gemini.api.url}")
    private String apiUrl;

    private final RestTemplate restTemplate = new RestTemplate();

    /**
     * Calls the real Google Gemini API to validate the medical coding
     * versus the billed amount in TND.
     * Returns an AI-generated warning string, or null if the claim looks valid.
     */
    public String validateMedicalTreatmentAndCost(String description, String careType, BigDecimal amount) {
        if (description == null || amount == null) return null;

        String prompt = buildPrompt(description, careType, amount);

        try {
            String url = apiUrl + "?key=" + apiKey;

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);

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

            HttpEntity<Map<String, Object>> entity = new HttpEntity<>(requestBody, headers);
            ResponseEntity<Map> response = restTemplate.postForEntity(url, entity, Map.class);

            String responseText = extractTextFromGeminiResponse(response.getBody());
            log.info("Gemini AI response for '{}' at {} TND: {}", description, amount, responseText);

            return parseAiDecision(responseText);

        } catch (Exception e) {
            log.warn("Gemini API call failed, falling back to local heuristic. Error: {}", e.getMessage());
            return localFallback(description, careType, amount);
        }
    }

    private String buildPrompt(String description, String careType, BigDecimal amount) {
        return String.format("""
                You are an expert medical insurance auditor in Tunisia.
                Analyze the following insurance claim and determine if there is a billing mismatch.
                
                Claim details:
                - Description (from doctor): "%s"
                - Care Type: %s
                - Billed Amount: %.2f TND (Tunisian Dinars)
                
                Tunisia context: Average prices (private clinic):
                - General consultation: 50–90 TND
                - Blood test / CBC panel: 30–120 TND
                - X-Ray: 60–150 TND
                - MRI: 400–900 TND
                - Dental consultation: 80–200 TND
                - Root canal: 200–800 TND
                - Cardiology/ECG: 100–350 TND
                - Surgery (minor): 800–3000 TND
                - Emergency: 150–500 TND
                
                Instructions:
                1. Evaluate if the billed amount is reasonable for the described treatment.
                2. If the amount looks NORMAL: respond with exactly the word "VALID" on the first line.
                3. If the amount is SUSPICIOUS (too high or too low by more than 50%%): respond with "FLAG" on the first line, then provide ONE concise sentence explaining why (mentioning the billed amount and expected range in TND).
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
     */
    private String parseAiDecision(String responseText) {
        if (responseText == null || responseText.isBlank()) return null;
        String trimmed = responseText.trim();
        if (trimmed.toUpperCase().startsWith("FLAG")) {
            // Strip the "FLAG" header and return the explanation
            String reason = trimmed.replaceFirst("(?i)^FLAG\\s*[:\\-]*\\s*", "").trim();
            return "Gemini AI Medical Audit: " + (reason.isEmpty() ? "Suspicious billing detected. Manual review required." : reason);
        }
        return null; // VALID
    }

    /**
     * Local fallback heuristic if Gemini API is unavailable.
     */
    private String localFallback(String description, String careType, BigDecimal amount) {
        double billed = amount.doubleValue();
        String desc = description.toLowerCase();

        if ((desc.contains("routine") || desc.contains("checkup") || desc.contains("générale")) && billed > 200) {
            return String.format("AI Fallback Alert: Billed %.2f TND for a routine consultation, which exceeds the expected 50–90 TND range.", billed);
        }
        if (desc.contains("blood") || desc.contains("analyse") || desc.contains("bilan")) {
            if (billed > 250) return String.format("AI Fallback Alert: Billed %.2f TND for blood/lab work; expected 30–120 TND.", billed);
        }
        if (desc.contains("mri") || desc.contains("irm")) {
            if (billed > 1500) return String.format("AI Fallback Alert: MRI billed at %.2f TND, well above the 400–900 TND range.", billed);
        }
        if ("GENERAL".equalsIgnoreCase(careType) && billed > 300) {
            return String.format("AI Fallback Alert: %.2f TND is unusually high for general care without specific justification.", billed);
        }
        return null;
    }
}
