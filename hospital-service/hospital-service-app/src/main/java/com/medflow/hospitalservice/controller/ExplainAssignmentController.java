package com.medflow.hospitalservice.controller;

import com.medflow.hospitalservice.dto.GlobalAssignmentAnalysisResponse;
import com.medflow.hospitalservice.dto.AssignmentExplanationResponse;
import com.medflow.hospitalservice.dto.ExplainAssignmentRequest;
import com.medflow.hospitalservice.dto.ExplainAssignmentResponse;
import com.medflow.hospitalservice.security.JwtClaimsExtractor;
import com.medflow.hospitalservice.service.AssignmentExplanationService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class ExplainAssignmentController {

    private final AssignmentExplanationService assignmentExplanationService;
    private final JwtClaimsExtractor jwtClaimsExtractor;

    @PostMapping("/explain-assignment")
    public ResponseEntity<ExplainAssignmentResponse> explainAssignment(
            @Valid @org.springframework.web.bind.annotation.RequestBody ExplainAssignmentRequest request) {
        return ResponseEntity.ok(assignmentExplanationService.buildExplanation(request));
    }

    @PreAuthorize("hasAnyRole('STAFF_ADMIN','HOSPITAL','DOCTOR','NURSE')")
    @PostMapping("/explain-assignment/staff/{staffId}")
    public ResponseEntity<AssignmentExplanationResponse> explainAssignmentForStaff(@PathVariable UUID staffId) {
        UUID hospitalId = jwtClaimsExtractor.getRequiredHospitalId();
        return ResponseEntity.ok(assignmentExplanationService.explainAssignmentForStaff(hospitalId, staffId));
    }

    @PreAuthorize("hasAnyRole('STAFF_ADMIN','HOSPITAL')")
    @GetMapping("/assignment-analysis/global")
    public ResponseEntity<GlobalAssignmentAnalysisResponse> analyzeGlobalAssignment() {
        UUID hospitalId = jwtClaimsExtractor.getRequiredHospitalId();
        return ResponseEntity.ok(assignmentExplanationService.analyzeGlobalAssignment(hospitalId));
    }
}