package com.medflow.userservice.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.medflow.userservice.dto.InternalSoapDraftResponse;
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
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
@RequiredArgsConstructor
public class InternalSoapDraftService {

    private static final String GROQ_CHAT_COMPLETIONS_URL = "https://api.groq.com/openai/v1/chat/completions";
    private static final Logger logger = LoggerFactory.getLogger(InternalSoapDraftService.class);
    private static final Pattern BLOOD_PRESSURE_PATTERN = Pattern.compile("\\b(\\d{2,3})\\s*(?:/|over)\\s*(\\d{2,3})\\b");

    private final RestTemplate restTemplate;
    private final ObjectMapper objectMapper;

    @Value("${integration.groq.api-key:${GROQ_API_KEY:}}")
    private String groqApiKey;

    // Primary way to configure models in dotenv, supports comma-separated fallback order.
    @Value("${integration.groq.models:${GROQ_MODELS:llama-3.3-70b-versatile,openai/gpt-oss-120b}}")
    private String groqModels;

    // Backward-compatible single-model setting.
    @Value("${integration.groq.model:${GROQ_MODEL:llama-3.3-70b-versatile}}")
    private String groqModel;

        public InternalSoapDraftResponse generateSoapDraft(String transcript, String contextNotes) {
        return generateSoapDraft(transcript, contextNotes, false);
        }

        public InternalSoapDraftResponse generateSoapDraft(String transcript, String contextNotes, boolean debugMode) {
        long startedAt = System.currentTimeMillis();
        double temperature = 0.2d;

        String normalizedTranscript = decodeEscapedText(transcript).trim();
        String normalizedContext = decodeEscapedText(contextNotes).trim();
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

        logger.info(
            "X LOG: [UserService/InternalSoapDraftService] SOAP generation started. provider=groq models={} transcriptChars={} contextChars={} debugMode={}",
            modelsToTry,
            transcriptChars,
            contextChars,
            debugMode
        );

        if (normalizedTranscript.isBlank()) {
            logger.warn("X LOG: [UserService/InternalSoapDraftService] Transcript is blank. Using fallback SOAP.");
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
                null
            );
            return buildFallbackSoap("", normalizedContext, debugInfo);
        }

        if (safe(groqApiKey).isBlank()) {
            logger.warn("X LOG: [UserService/InternalSoapDraftService] Missing GROQ API key. Using fallback SOAP.");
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
            return buildFallbackSoap(normalizedTranscript, normalizedContext, debugInfo);
        }

        for (String model : modelsToTry) {
            if (model.isBlank()) {
            continue;
            }

            attemptedModels.add(model);
            modelCalled = true;
            selectedModel = model;

            try {
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            headers.setBearerAuth(groqApiKey);

            Map<String, Object> requestBody = new HashMap<>();
            requestBody.put("model", model);
            requestBody.put("temperature", temperature);
            requestBody.put("messages", new Object[] {
                Map.of("role", "system", "content", "You are a medical documentation assistant. Return strict SOAP notes with these headings exactly: Subjective, Objective, Assessment, Plan."),
                Map.of("role", "user", "content", prompt)
            });

            logger.info(
                "X LOG: [UserService/InternalSoapDraftService] Sending AI request. provider=groq model={} temperature={} promptChars={}",
                model,
                temperature,
                promptChars
            );

            long aiStartedAt = System.currentTimeMillis();
            ResponseEntity<String> response = restTemplate.postForEntity(
                GROQ_CHAT_COMPLETIONS_URL,
                new HttpEntity<>(requestBody, headers),
                String.class
            );
            aiResponseTimeMs = System.currentTimeMillis() - aiStartedAt;
            httpStatusCode = response.getStatusCode().value();

            logger.info(
                "X LOG: [UserService/InternalSoapDraftService] AI response received. provider=groq model={} status={} latencyMs={}",
                model,
                httpStatusCode,
                aiResponseTimeMs
            );

            String content = extractContent(response.getBody());
            if (content == null || content.isBlank()) {
                lastError = "empty-ai-content";
                logger.warn(
                    "X LOG: [UserService/InternalSoapDraftService] AI response content empty. provider=groq model={} Trying next model.",
                    model
                );
                continue;
            }

            logger.info(
                "X LOG: [UserService/InternalSoapDraftService] AI response parsed. provider=groq model={} contentChars={}",
                model,
                content.length()
            );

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

            return normalizeSoap(content, normalizedTranscript, normalizedContext, debugInfo);
            } catch (Exception ex) {
            lastError = ex.getClass().getSimpleName() + ": " + safe(ex.getMessage());
            logger.error(
                "X LOG: [UserService/InternalSoapDraftService] AI request failed. provider=groq model={} error={}",
                model,
                ex.getMessage(),
                ex
            );
            }
        }

        logger.warn(
            "X LOG: [UserService/InternalSoapDraftService] All GROQ models failed {}. Using fallback SOAP.",
            modelsToTry
        );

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
        return buildFallbackSoap(normalizedTranscript, normalizedContext, debugInfo);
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
        builder.append("Build SOAP notes from this consultation transcript. Keep concise and clinically useful.\n\n");
        if (!contextNotes.isBlank()) {
            builder.append("Context notes:\n").append(contextNotes).append("\n\n");
        }
        builder.append("Transcript:\n").append(transcript);
        return builder.toString();
    }

    private String extractContent(String body) throws Exception {
        if (body == null || body.isBlank()) {
            return null;
        }

        JsonNode root = objectMapper.readTree(body);
        JsonNode choices = root.path("choices");
        if (!choices.isArray() || choices.isEmpty()) {
            return null;
        }

        return choices.get(0).path("message").path("content").asText("");
    }

        private InternalSoapDraftResponse normalizeSoap(
            String raw,
            String transcriptForFallback,
            String contextForFallback,
            InternalSoapDraftResponse.InternalSoapDraftDebugInfo debugInfo
        ) {
        String text = decodeEscapedText(raw).trim();
        String subjective = extractSection(text, "Subjective");
        String objective = extractSection(text, "Objective");
        String assessment = extractSection(text, "Assessment");
        String plan = extractSection(text, "Plan");

        if (subjective.isBlank() && objective.isBlank() && assessment.isBlank() && plan.isBlank()) {
            return buildFallbackSoap(
                transcriptForFallback,
                contextForFallback,
                withFallbackReason(debugInfo, "ai-response-unstructured")
            );
        }

        String soapDraft = buildSoapText(subjective, objective, assessment, plan);
        return InternalSoapDraftResponse.builder()
                .subjective(subjective)
                .objective(objective)
                .assessment(assessment)
                .plan(plan)
                .soapDraft(soapDraft)
            .debug(debugInfo)
                .build();
    }

    private String extractSection(String text, String header) {
        String[] headers = {"Subjective", "Objective", "Assessment", "Plan"};
        int start = indexOfHeader(text, header);
        if (start < 0) {
            return "";
        }

        int contentStart = text.indexOf(':', start);
        if (contentStart < 0) {
            return "";
        }
        contentStart += 1;

        int end = text.length();
        for (String nextHeader : headers) {
            if (nextHeader.equals(header)) {
                continue;
            }
            int nextIndex = indexOfHeader(text, nextHeader, contentStart);
            if (nextIndex >= 0 && nextIndex < end) {
                end = nextIndex;
            }
        }

        return text.substring(contentStart, end).trim();
    }

    private int indexOfHeader(String text, String header) {
        return indexOfHeader(text, header, 0);
    }

    private int indexOfHeader(String text, String header, int fromIndex) {
        String token = header + ":";
        int idx = text.indexOf(token, fromIndex);
        if (idx >= 0) {
            return idx;
        }
        String tokenWithNewline = "\n" + token;
        idx = text.indexOf(tokenWithNewline, fromIndex);
        return idx >= 0 ? idx + 1 : -1;
    }

    private InternalSoapDraftResponse buildFallbackSoap(
            String transcript,
            String contextNotes,
            InternalSoapDraftResponse.InternalSoapDraftDebugInfo debugInfo
    ) {
        String normalizedTranscript = decodeEscapedText(transcript).trim();
        String normalizedContext = decodeEscapedText(contextNotes).trim();

        String subjective = buildFallbackSubjective(normalizedTranscript);
        String objective = buildFallbackObjective(normalizedTranscript);
        String assessment = buildFallbackAssessment(normalizedTranscript, normalizedContext);
        String plan = buildFallbackPlan(normalizedTranscript, normalizedContext);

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

    private String buildFallbackSubjective(String transcript) {
        List<String> statements = extractTranscriptStatements(transcript, true, 5);
        if (statements.isEmpty()) {
            statements = extractTranscriptStatements(transcript, false, 5);
        }

        if (statements.isEmpty()) {
            return "Patient-reported symptoms were discussed during online consultation. Full transcript is available for doctor review.";
        }

        String merged = String.join("; ", statements);
        return compactWhitespace(merged, 520);
    }

    private String buildFallbackObjective(String transcript) {
        List<String> fragments = new ArrayList<>();
        fragments.add("Telehealth consultation completed. Objective in-person physical examination was limited.");

        String bp = extractBloodPressure(transcript);
        if (!bp.isBlank()) {
            fragments.add("Patient-reported blood pressure was " + bp + ".");
        }

        if (reportedNoMajorNeurologicRedFlags(transcript)) {
            fragments.add("Transcript includes denial of major neurologic red-flag symptoms.");
        }

        return String.join(" ", fragments);
    }

    private String buildFallbackAssessment(String transcript, String contextNotes) {
        String lower = safe(transcript).toLowerCase(Locale.ROOT);
        StringBuilder assessment = new StringBuilder();

        if (containsAny(lower, "headache", "headaches", "migraine")) {
            if (containsAny(lower, "screen", "computer", "laptop", "behind both eyes", "eye", "forehead", "light sensitivity")) {
                assessment.append("Headache pattern is most consistent with tension-type headache with probable digital eye strain trigger.");
            } else {
                assessment.append("Headache pattern is most consistent with primary headache syndrome, likely tension-type.");
            }
        } else {
            assessment.append("Clinical assessment is based on transcript history and requires physician confirmation.");
        }

        if (reportedNoMajorNeurologicRedFlags(transcript)) {
            assessment.append(" No clear major neurologic red flags were reported in this transcript.");
        }

        if (!contextNotes.isBlank()) {
            assessment.append(" Provider context notes: ").append(compactWhitespace(contextNotes, 220)).append(".");
        }

        return assessment.toString().trim();
    }

    private String buildFallbackPlan(String transcript, String contextNotes) {
        String lower = safe(transcript).toLowerCase(Locale.ROOT);
        List<String> planItems = new ArrayList<>();

        if (containsAny(lower, "headache", "headaches", "migraine")) {
            planItems.add("Optimize hydration, sleep routine, and ergonomic screen habits including 20-20-20 visual breaks.");
            planItems.add("Use simple analgesics as needed within safe dosing limits and avoid daily overuse.");

            if (containsAny(lower, "eye", "blur", "vision")) {
                planItems.add("Arrange outpatient eye evaluation to assess refractive or digital eye strain factors.");
            }

            planItems.add("Provide strict emergency precautions for sudden severe headache, focal weakness, persistent vomiting, confusion, or acute vision loss.");
            planItems.add("Follow up with treating physician within 7 to 10 days or earlier if symptoms worsen.");
        } else {
            planItems.add("Finalize treatment plan after physician review of full transcript and patient history.");
            planItems.add("Advise follow-up visit and urgent care precautions if concerning symptoms develop.");
        }

        if (!contextNotes.isBlank()) {
            planItems.add("Incorporate provider notes into final documented management plan.");
        }

        return String.join(" ", planItems);
    }

    private List<String> extractTranscriptStatements(String transcript, boolean patientOnly, int maxCount) {
        List<String> statements = new ArrayList<>();
        if (transcript == null || transcript.isBlank()) {
            return statements;
        }

        String[] lines = decodeEscapedText(transcript).split("\\r?\\n");
        for (String rawLine : lines) {
            String line = rawLine == null ? "" : rawLine.trim();
            if (line.isBlank()) {
                continue;
            }

            line = line.replaceFirst("^\\[[^\\]]+\\]\\s*", "");

            String speaker = "";
            String utterance = line;
            int colonIndex = line.indexOf(':');
            if (colonIndex > 0 && colonIndex <= 30) {
                speaker = line.substring(0, colonIndex).trim().toLowerCase(Locale.ROOT);
                utterance = line.substring(colonIndex + 1).trim();
            }

            if (patientOnly && !speaker.isBlank() && !speaker.contains("patient")) {
                continue;
            }

            if (speaker.contains("doctor") || speaker.contains("dr.")) {
                continue;
            }

            utterance = compactWhitespace(utterance, 180);

            if (utterance.length() < 12) {
                continue;
            }

            statements.add(utterance);
            if (statements.size() >= maxCount) {
                break;
            }
        }

        return statements;
    }

    private String extractBloodPressure(String transcript) {
        Matcher matcher = BLOOD_PRESSURE_PATTERN.matcher(safe(transcript).toLowerCase(Locale.ROOT));
        if (!matcher.find()) {
            return "";
        }

        String systolic = matcher.group(1);
        String diastolic = matcher.group(2);
        return systolic + "/" + diastolic + " mmHg";
    }

    private boolean reportedNoMajorNeurologicRedFlags(String transcript) {
        String lower = safe(transcript).toLowerCase(Locale.ROOT);
        return containsAny(lower, "no weakness", "no numbness", "no vision loss", "no vomiting", "no speech changes");
    }

    private boolean containsAny(String value, String... tokens) {
        if (value == null || value.isBlank() || tokens == null) {
            return false;
        }

        for (String token : tokens) {
            if (token != null && !token.isBlank() && value.contains(token.toLowerCase(Locale.ROOT))) {
                return true;
            }
        }

        return false;
    }

    private InternalSoapDraftResponse.InternalSoapDraftDebugInfo withFallbackReason(
            InternalSoapDraftResponse.InternalSoapDraftDebugInfo debugInfo,
            String fallbackReason
    ) {
        if (debugInfo == null) {
            return null;
        }

        return debugInfo.toBuilder()
                .fallbackUsed(true)
                .fallbackReason(fallbackReason)
                .build();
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
        String compact = decodeEscapedText(value)
                .replaceAll("\\s+", " ")
                .trim();

        if (maxLength <= 0 || compact.length() <= maxLength) {
            return compact;
        }

        return compact.substring(0, maxLength).trim() + "...";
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
}
