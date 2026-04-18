package com.medflow.stockservice.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.*;

@Service
public class AiService {

    @Value("${gemini.api.key}")
    private String apiKey;

    private final RestTemplate restTemplate = new RestTemplate();

    public String askGemini(String question) {

        // 🔥 MODELS (ordre important)
        List<String> models = List.of(
                "gemini-2.5-flash", // rapide mais instable
                "gemini-2.0-flash"  // fallback stable
        );

        for (String model : models) {

            try {
                String url = "https://generativelanguage.googleapis.com/v1beta/models/"
                        + model + ":generateContent?key=" + apiKey;

                Map<String, Object> body = Map.of(
                        "contents", List.of(
                                Map.of(
                                        "parts", List.of(
                                                Map.of("text", question)
                                        )
                                )
                        )
                );

                HttpHeaders headers = new HttpHeaders();
                headers.setContentType(MediaType.APPLICATION_JSON);

                HttpEntity<Map<String, Object>> request = new HttpEntity<>(body, headers);

                ResponseEntity<Map> response =
                        restTemplate.postForEntity(url, request, Map.class);

                if (response.getBody() == null) continue;

                List candidates = (List) response.getBody().get("candidates");
                if (candidates == null || candidates.isEmpty()) continue;

                Map first = (Map) candidates.get(0);
                Map content = (Map) first.get("content");
                List parts = (List) content.get("parts");
                Map textPart = (Map) parts.get(0);

                return textPart.get("text").toString();

            } catch (Exception e) {
                System.out.println("❌ Model failed: " + model);
            }
        }

        // 🔥 SI TOUT ÉCHOUE
        return "⚠️ AI is temporarily overloaded. Please try again in a few seconds.";
    }
}
