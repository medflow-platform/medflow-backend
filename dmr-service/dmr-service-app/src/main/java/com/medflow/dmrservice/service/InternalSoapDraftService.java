package com.medflow.dmrservice.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.medflow.dmrservice.dto.InternalSoapDraftResponse;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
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
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
@RequiredArgsConstructor
public class InternalSoapDraftService {

    private static final String GROQ_CHAT_COMPLETIONS_URL = "https://api.groq.com/openai/v1/chat/completions";
    private static final Logger logger = LoggerFactory.getLogger(InternalSoapDraftService.class);

    private final RestTemplate restTemplate;
    private final ObjectMapper objectMapper;

    @Value("${integration.groq.api-key:${GROQ_API_KEY:}}")
    private String groqApiKey;

    @Value("${integration.groq.models:${GROQ_MODELS:llama-3.3-70b-versatile,openai/gpt-oss-120b}}")
    private String groqModels;

    @Value("${integration.groq.model:${GROQ_MODEL:llama-3.3-70b-versatile}}")
    private String groqModel;

    public InternalSoapDraftResponse generateSoapDraft(String transcript, String contextNotes) {
        return generateSoapDraft(transcript, contextNotes, false);
    }

    public InternalSoapDraftResponse generateSoapDraft(String transcript, String contextNotes, boolean debugMode) {
        long startedAt = System.currentTimeMillis();
        double temperature = 0.15d;

        String normalizedTranscript = decodeEscapedText(transcript);
        String normalizedContext = decodeEscapedText(contextNotes);
        String prompt = buildPrompt(normalizedTranscript, normalizedContext);

        int transcriptChars = normalizedTranscript.length();
        int contextChars = normalizedContext.length();
        int promptChars = prompt.length();

        List<String> modelsToTry = resolveGroqModels();
        List<String> attemptedModels = new ArrayList<>();

        boolean modelCalled = false;
        String selectedModel = null;
        Integer httpStatusCode = null;
        Long aiResponseTimeMs = null;
        String lastError = null;
        String lastUnstructuredAiContent = "";

        logger.info(
                "X LOG: [DMR/InternalSoapDraftService] SOAP generation started. provider=groq models={} transcriptChars={} contextChars={} debugMode= {}",
                modelsToTry,
                transcriptChars,
                contextChars,
                debugMode
        );

        if (normalizedTranscript.isBlank()) {
            InternalSoapDraftResponse.InternalSoapDraftDebugInfo debugInfo = buildDebugInfo(
                    debugMode,
                    false,
                    true,
                    "blank-transcript",
                    null,
                    modelsToTry,
                    attemptedModels,
                    temperature,
                    transcriptChars,
                    contextChars,
                    promptChars,
                    null,
                    null,
                    System.currentTimeMillis() - startedAt,
                    "Transcript is empty"
            );
            return buildSourceFallbackSoap(normalizedTranscript, normalizedContext, debugInfo);
        }

        if (safe(groqApiKey).isBlank()) {
            InternalSoapDraftResponse.InternalSoapDraftDebugInfo debugInfo = buildDebugInfo(
                    debugMode,
                    false,
                    true,
                    "missing-groq-api-key",
                    null,
                    modelsToTry,
                    attemptedModels,
                    temperature,
                    transcriptChars,
                    contextChars,
                    promptChars,
                    null,
                    null,
                    System.currentTimeMillis() - startedAt,
                    "GROQ_API_KEY is empty"
            );
            return buildSourceFallbackSoap(normalizedTranscript, normalizedContext, debugInfo);
        }

        for (String model : modelsToTry) {
            if (model.isBlank()) {
                continue;
            }

            attemptedModels.add(model);
            modelCalled = true;
            selectedModel = model;

            try {
                AiCallResult aiCall = requestSoapFromModel(model, prompt, temperature);
                httpStatusCode = aiCall.httpStatusCode();
                aiResponseTimeMs = aiCall.responseTimeMs();

                String content = safe(aiCall.content());
                if (content.isBlank()) {
                    lastError = "empty-ai-content";
                    logger.warn(
                            "X LOG: [DMR/InternalSoapDraftService] Empty AI content. provider=groq model={}",
                            model
                    );
                    continue;
                }

                SoapSections sections = parseSoapSections(content);
                if (sections.hasAnySection()) {
                    InternalSoapDraftResponse.InternalSoapDraftDebugInfo debugInfo = buildDebugInfo(
                            debugMode,
                            true,
                            false,
                            null,
                            selectedModel,
                            modelsToTry,
                            attemptedModels,
                            temperature,
                            transcriptChars,
                            contextChars,
                            promptChars,
                            httpStatusCode,
                            aiResponseTimeMs,
                            System.currentTimeMillis() - startedAt,
                            null
                    );
                    return buildStructuredSoapResponse(sections, debugInfo);
                }

                lastUnstructuredAiContent = content;
                lastError = "ai-response-unstructured";
                logger.warn(
                        "X LOG: [DMR/InternalSoapDraftService] Unstructured AI response. provider=groq model={}",
                        model
                );
            } catch (Exception ex) {
                lastError = ex.getClass().getSimpleName() + ": " + safe(ex.getMessage());
                logger.error(
                        "X LOG: [DMR/InternalSoapDraftService] AI request failed. provider=groq model={} error={}",
                        model,
                        ex.getMessage(),
                        ex
                );
            }
        }

        if (!lastUnstructuredAiContent.isBlank()) {
            InternalSoapDraftResponse.InternalSoapDraftDebugInfo debugInfo = buildDebugInfo(
                    debugMode,
                    modelCalled,
                    true,
                    "ai-response-unstructured",
                    selectedModel,
                    modelsToTry,
                    attemptedModels,
                    temperature,
                    transcriptChars,
                    contextChars,
                    promptChars,
                    httpStatusCode,
                    aiResponseTimeMs,
                    System.currentTimeMillis() - startedAt,
                    lastError
            );
            return buildUnstructuredAiFallbackSoap(lastUnstructuredAiContent, normalizedContext, debugInfo);
        }

        InternalSoapDraftResponse.InternalSoapDraftDebugInfo debugInfo = buildDebugInfo(
                debugMode,
                modelCalled,
                true,
                "all-models-failed",
                selectedModel,
                modelsToTry,
                attemptedModels,
                temperature,
                transcriptChars,
                contextChars,
                promptChars,
                httpStatusCode,
                aiResponseTimeMs,
                System.currentTimeMillis() - startedAt,
                lastError
        );
        return buildSourceFallbackSoap(normalizedTranscript, normalizedContext, debugInfo);
    }

    private AiCallResult requestSoapFromModel(String model, String prompt, double temperature) throws Exception {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.setBearerAuth(groqApiKey);

        Map<String, Object> requestBody = new HashMap<>();
        requestBody.put("model", model);
        requestBody.put("temperature", temperature);
        requestBody.put("messages", new Object[]{
                Map.of(
                        "role",
                        "system",
                        "content",
                        "You are a medical documentation assistant. Use only the provided transcript/context. Return exactly four sections with these headings: Subjective, Objective, Assessment, Plan."
                ),
                Map.of("role", "user", "content", prompt)
        });

        long aiStartedAt = System.currentTimeMillis();
        ResponseEntity<String> response = restTemplate.postForEntity(
                GROQ_CHAT_COMPLETIONS_URL,
                new HttpEntity<>(requestBody, headers),
                String.class
        );
        long aiResponseTimeMs = System.currentTimeMillis() - aiStartedAt;
        int status = response.getStatusCode().value();

        logger.info(
                "X LOG: [DMR/InternalSoapDraftService] AI response received. provider=groq model={} status={} latencyMs={}",
                model,
                status,
                aiResponseTimeMs
        );

        String content = extractContent(response.getBody());
        return new AiCallResult(content, status, aiResponseTimeMs);
    }

    private List<String> resolveGroqModels() {
        List<String> models = new ArrayList<>();
        String rawList = safe(groqModels);

        if (!rawList.isBlank()) {
            for (String candidate : rawList.split(",")) {
                String normalized = safe(candidate);
                if (!normalized.isBlank() && !models.contains(normalized)) {
                    models.add(normalized);
                }
            }
        }

        if (models.isEmpty()) {
            String legacySingleModel = safe(groqModel);
            if (!legacySingleModel.isBlank()) {
                models.add(legacySingleModel);
            }
        }

        if (models.isEmpty()) {
            models.add("llama-3.3-70b-versatile");
            models.add("openai/gpt-oss-120b");
        }

        return models;
    }

    private String buildPrompt(String transcript, String contextNotes) {
        StringBuilder builder = new StringBuilder();
        builder.append("Generate SOAP notes from this consultation data. Keep it concise and specific to this case.\n\n");
        if (!contextNotes.isBlank()) {
            builder.append("Context notes:\n").append(contextNotes).append("\n\n");
        }
        builder.append("Transcript:\n").append(transcript);
        return builder.toString();
    }

    private String extractContent(String body) throws Exception {
        if (body == null || body.isBlank()) {
            return "";
        }

        JsonNode root = objectMapper.readTree(body);
        JsonNode choices = root.path("choices");
        if (!choices.isArray() || choices.isEmpty()) {
            return "";
        }

        return choices.get(0).path("message").path("content").asText("");
    }

    private SoapSections parseSoapSections(String rawText) {
        String normalized = decodeEscapedText(rawText);
        return new SoapSections(
                extractSection(normalized, "Subjective"),
                extractSection(normalized, "Objective"),
                extractSection(normalized, "Assessment"),
                extractSection(normalized, "Plan")
        );
    }

    private String extractSection(String text, String header) {
        String patternText = "(?is)(?:^|\\n)\\s*\\*{0,2}"
                + Pattern.quote(header)
                + "\\*{0,2}\\s*:?\\s*(.*?)(?=\\n\\s*\\*{0,2}(?:Subjective|Objective|Assessment|Plan)\\*{0,2}\\s*:?|\\z)";
        Matcher matcher = Pattern.compile(patternText).matcher(text);
        if (!matcher.find()) {
            return "";
        }

        return stripFormatting(matcher.group(1));
    }

    private InternalSoapDraftResponse buildStructuredSoapResponse(
            SoapSections sections,
            InternalSoapDraftResponse.InternalSoapDraftDebugInfo debugInfo
    ) {
        return InternalSoapDraftResponse.builder()
                .subjective(sections.subjective())
                .objective(sections.objective())
                .assessment(sections.assessment())
                .plan(sections.plan())
                .soapDraft(buildSoapText(
                        sections.subjective(),
                        sections.objective(),
                        sections.assessment(),
                        sections.plan()
                ))
                .debug(debugInfo)
                .build();
    }

    private InternalSoapDraftResponse buildUnstructuredAiFallbackSoap(
            String aiContent,
            String contextNotes,
            InternalSoapDraftResponse.InternalSoapDraftDebugInfo debugInfo
    ) {
        String subjective = compactWhitespace(stripFormatting(aiContent), 1800);
        String objective = compactWhitespace(stripFormatting(contextNotes), 1000);
        String assessment = "";
        String plan = "";

        return InternalSoapDraftResponse.builder()
                .subjective(subjective)
                .objective(objective)
                .assessment(assessment)
                .plan(plan)
                .soapDraft(buildSoapText(subjective, objective, assessment, plan))
                .debug(debugInfo)
                .build();
    }

    private InternalSoapDraftResponse buildSourceFallbackSoap(
            String transcript,
            String contextNotes,
            InternalSoapDraftResponse.InternalSoapDraftDebugInfo debugInfo
    ) {
        String subjective = compactWhitespace(stripFormatting(transcript), 1800);
        String objective = compactWhitespace(stripFormatting(contextNotes), 1000);

        if (subjective.isBlank() && !objective.isBlank()) {
            subjective = objective;
            objective = "";
        }

        String assessment = "";
        String plan = "";

        return InternalSoapDraftResponse.builder()
                .subjective(subjective)
                .objective(objective)
                .assessment(assessment)
                .plan(plan)
                .soapDraft(buildSoapText(subjective, objective, assessment, plan))
                .debug(debugInfo)
                .build();
    }

    private String buildSoapText(String subjective, String objective, String assessment, String plan) {
        return "Subjective: " + safe(subjective) + "\n\n"
                + "Objective: " + safe(objective) + "\n\n"
                + "Assessment: " + safe(assessment) + "\n\n"
                + "Plan: " + safe(plan);
    }

    private String stripFormatting(String value) {
        return safe(value)
                .replaceAll("\\*\\*([^*]+)\\*\\*", "$1")
                .replaceAll("__([^_]+)__", "$1")
                .replaceAll("^(?:[-*])\\s+", "")
                .trim();
    }

    private InternalSoapDraftResponse.InternalSoapDraftDebugInfo buildDebugInfo(
            boolean debugMode,
            boolean modelCalled,
            boolean fallbackUsed,
            String fallbackReason,
            String selectedModel,
            List<String> configuredModels,
            List<String> attemptedModels,
            Double temperature,
            Integer transcriptChars,
            Integer contextChars,
            Integer promptChars,
            Integer httpStatusCode,
            Long aiResponseTimeMs,
            Long totalResponseTimeMs,
            String error
    ) {
        if (!debugMode) {
            return null;
        }

        return InternalSoapDraftResponse.InternalSoapDraftDebugInfo.builder()
                .modelCalled(modelCalled)
                .fallbackUsed(fallbackUsed)
                .fallbackReason(fallbackReason)
                .provider("groq")
                .selectedModel(selectedModel)
                .configuredModels(configuredModels == null ? List.of() : new ArrayList<>(configuredModels))
                .attemptedModels(attemptedModels == null ? List.of() : new ArrayList<>(attemptedModels))
                .temperature(temperature)
                .transcriptChars(transcriptChars)
                .contextChars(contextChars)
                .promptChars(promptChars)
                .httpStatusCode(httpStatusCode)
                .aiResponseTimeMs(aiResponseTimeMs)
                .totalResponseTimeMs(totalResponseTimeMs)
                .error(error)
                .build();
    }

    private String compactWhitespace(String value, int maxLength) {
        String compact = decodeEscapedText(value).replaceAll("\\s+", " ").trim();
        if (maxLength <= 0 || compact.length() <= maxLength) {
            return compact;
        }

        return compact.substring(0, maxLength).trim();
    }

    private String decodeEscapedText(String value) {
        if (value == null) {
            return "";
        }

        return value
                .replace("\\r\\n", "\n")
                .replace("\\n", "\n")
                .replace("\\t", "\t")
                .replace("\r\n", "\n")
                .trim();
    }

    private String safe(String value) {
        return value == null ? "" : value.trim();
    }

    private record AiCallResult(String content, Integer httpStatusCode, Long responseTimeMs) {
    }

    private record SoapSections(String subjective, String objective, String assessment, String plan) {
        private boolean hasAnySection() {
            return !safe(subjective).isBlank()
                    || !safe(objective).isBlank()
                    || !safe(assessment).isBlank()
                    || !safe(plan).isBlank();
        }

        private String safe(String value) {
            return value == null ? "" : value.trim();
        }
    }
}
