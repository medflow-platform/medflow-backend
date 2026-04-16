package com.medflow.userservice.controller;

import com.medflow.userservice.dto.InternalSoapDraftRequest;
import com.medflow.userservice.dto.InternalSoapDraftResponse;
import com.medflow.userservice.service.InternalSoapDraftService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/internal/ai")
@RequiredArgsConstructor
public class InternalAiController {

    private final InternalSoapDraftService internalSoapDraftService;

    @PostMapping("/soap-draft")
    public ResponseEntity<InternalSoapDraftResponse> generateSoapDraft(@RequestBody InternalSoapDraftRequest request) {
        boolean debugMode = request == null || request.getDebugMode() == null || Boolean.TRUE.equals(request.getDebugMode());
        InternalSoapDraftResponse response = internalSoapDraftService.generateSoapDraft(
                request != null ? request.getTranscript() : null,
            request != null ? request.getContextNotes() : null,
            debugMode
        );
        return ResponseEntity.ok(response);
    }
}
