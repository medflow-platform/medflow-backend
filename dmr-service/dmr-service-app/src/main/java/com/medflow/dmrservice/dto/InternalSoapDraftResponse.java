package com.medflow.dmrservice.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Builder;
import lombok.Value;

import java.util.List;

@Value
@Builder
@JsonIgnoreProperties(ignoreUnknown = true)
public class InternalSoapDraftResponse {
    String subjective;
    String objective;
    String assessment;
    String plan;
    String soapDraft;
    InternalSoapDraftDebugInfo debug;

    @Value
    @Builder(toBuilder = true)
    public static class InternalSoapDraftDebugInfo {
        boolean modelCalled;
        boolean fallbackUsed;
        String fallbackReason;
        String provider;
        String selectedModel;
        List<String> configuredModels;
        List<String> attemptedModels;
        Double temperature;
        Integer transcriptChars;
        Integer contextChars;
        Integer promptChars;
        Integer httpStatusCode;
        Long aiResponseTimeMs;
        Long totalResponseTimeMs;
        String error;
    }
}
