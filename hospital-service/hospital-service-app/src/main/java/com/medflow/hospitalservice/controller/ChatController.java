package com.medflow.hospitalservice.controller;

import com.medflow.hospitalservice.dto.ChatRequest;
import com.medflow.hospitalservice.dto.ChatResponse;
import com.medflow.hospitalservice.security.JwtClaimsExtractor;
import com.medflow.hospitalservice.service.ChatService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
@Slf4j
public class ChatController {

    private final ChatService chatService;
    private final JwtClaimsExtractor jwtClaimsExtractor;

    @PreAuthorize("hasAnyRole('STAFF_ADMIN','HOSPITAL','DOCTOR','NURSE')")
    @PostMapping("/chat")
    public ResponseEntity<ChatResponse> chat(@Valid @RequestBody ChatRequest request) {
        log.info("Chat endpoint called");
        UUID hospitalId = jwtClaimsExtractor.getRequiredHospitalId();
        return ResponseEntity.ok(chatService.chat(hospitalId, request));
    }

    @GetMapping("/chat/test")
    public ResponseEntity<String> test() {
        return ResponseEntity.ok("ChatController is working");
    }
}
