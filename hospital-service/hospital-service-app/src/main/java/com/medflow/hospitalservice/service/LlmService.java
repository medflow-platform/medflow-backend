package com.medflow.hospitalservice.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.github.cdimascio.dotenv.Dotenv;
import com.medflow.hospitalservice.dto.ExplainAssignmentRequest;
import com.medflow.hospitalservice.exception.ExternalServiceException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
@Slf4j
public class LlmService {

    private static final String GITHUB_MODELS_URL = "https://models.inference.ai.azure.com/chat/completions";
    private static final String MODEL_NAME = "gpt-5";
    private static final String DEFAULT_SYSTEM_PROMPT = "You are a reliable hospital backend assistant.";
    private static final Dotenv DOTENV = Dotenv.load();

    private final RestTemplate restTemplate;
    private final ObjectMapper objectMapper;

    private final String githubToken = DOTENV.get("GITHUB_TOKEN");

    public String explainAssignment(ExplainAssignmentRequest request) {
        if (!StringUtils.hasText(githubToken)) {
            throw new ExternalServiceException("GitHub token is not configured.");
        }

        JsonNode response = callGithubModels(buildPrompt(request));
        return extractExplanation(response);
    }

    public String callLLM(String prompt) {
        if (!StringUtils.hasText(githubToken)) {
            throw new ExternalServiceException("GitHub token is not configured.");
        }
        JsonNode response = callGithubModels(DEFAULT_SYSTEM_PROMPT, prompt);
        return extractExplanation(response);
    }

    private JsonNode callGithubModels(String prompt) {
        return callGithubModels(
                "You are a hospital operations assistant. Explain staff assignments clearly in English.",
                prompt);
    }

    private JsonNode callGithubModels(String systemPrompt, String prompt) {
        Map<String, Object> requestBody = new LinkedHashMap<>();
        requestBody.put("model", MODEL_NAME);
        requestBody.put("messages", List.of(
                Map.of(
                        "role", "system",
                        "content", systemPrompt),
                Map.of(
                        "role", "user",
                        "content", prompt)));

        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(githubToken.trim());
        headers.setContentType(MediaType.APPLICATION_JSON);

        try {
            HttpEntity<Map<String, Object>> entity = new HttpEntity<>(requestBody, headers);
            return restTemplate.exchange(GITHUB_MODELS_URL, HttpMethod.POST, entity, JsonNode.class).getBody();
        } catch (RestClientException ex) {
            throw new ExternalServiceException("Failed to call Model API.", ex);
        }
    }

    private String extractExplanation(JsonNode response) {
        if (response == null) {
            throw new ExternalServiceException("Model returned an empty response.");
        }

        JsonNode choices = response.path("choices");
        if (!choices.isArray() || choices.isEmpty()) {
            throw new ExternalServiceException("Model response did not contain any choices.");
        }

        String content = choices.get(0).path("message").path("content").asText("");
        if (!StringUtils.hasText(content)) {
            throw new ExternalServiceException("Model response did not contain an explanation.");
        }

        return content.trim();
    }

    private String buildPrompt(ExplainAssignmentRequest request) {
        StringBuilder prompt = new StringBuilder();
        prompt.append("Here are the constraints: ")
                .append(toPrettyJson(request.getConstraints()))
                .append("\n\n");
        prompt.append("Here are the assignments: ")
                .append(toPrettyJson(request.getAssignments()))
                .append("\n\n");
        prompt.append("Here is the staff data: ")
                .append(toPrettyJson(request.getStaff()))
                .append("\n\n");
        prompt.append("Here are the rooms involved: ")
                .append(toPrettyJson(request.getRooms()))
                .append("\n\n");
        prompt.append(
                "Explain the decisions and report anomalies. Reply in English, keep it concise, plain text, and structured with exactly these section titles on separate lines:\n")
                .append("Summary:\n")
                .append("Main reasons:\n")
                .append("Detected issues:\n")
                .append("Under each section, use short bullet points. If there are no anomalies, write: No anomalies detected. ")
                .append("Highlight rooms without nurses, workload overload, department conflicts, and inconsistent assignments.");

        return prompt.toString();
    }

    private String toPrettyJson(Object value) {
        try {
            return objectMapper.writerWithDefaultPrettyPrinter().writeValueAsString(value);
        } catch (JsonProcessingException ex) {
            log.warn("Unable to serialize explain-assignment payload to JSON", ex);
            return String.valueOf(value);
        }
    }
}