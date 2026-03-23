package com.medflow.insuranceservice.controller;

import com.medflow.insuranceservice.dto.ClaimRequestDTO;
import com.medflow.insuranceservice.dto.ClaimResponseDTO;
import com.medflow.insuranceservice.dto.PolicyCreateDTO;
import com.medflow.insuranceservice.dto.PolicyResponseDTO;
import com.medflow.insuranceservice.entity.enums.ClaimStatus;
import com.medflow.insuranceservice.service.InsuranceService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;

@RestController
@RequestMapping("/api/v1/insurance")
@RequiredArgsConstructor
public class InsuranceController {

    private final InsuranceService insuranceService;

    @PostMapping("/policies")
    public ResponseEntity<PolicyResponseDTO> registerPolicy(@Valid @RequestBody PolicyCreateDTO createDTO) {
        return new ResponseEntity<>(insuranceService.registerPolicy(createDTO), HttpStatus.CREATED);
    }

    @GetMapping("/policies/patient/{patientId}")
    public ResponseEntity<List<PolicyResponseDTO>> getPoliciesByPatientId(@PathVariable Long patientId) {
        return ResponseEntity.ok(insuranceService.getPoliciesByPatientId(patientId));
    }

    @GetMapping("/policies/{id}")
    public ResponseEntity<PolicyResponseDTO> getPolicyById(@PathVariable Long id) {
        return ResponseEntity.ok(insuranceService.getPolicyById(id));
    }

    @PostMapping("/claims")
    public ResponseEntity<ClaimResponseDTO> submitClaim(@Valid @RequestBody ClaimRequestDTO requestDTO) {
        return new ResponseEntity<>(insuranceService.submitClaim(requestDTO), HttpStatus.CREATED);
    }

    @GetMapping("/claims/policy/{policyId}")
    public ResponseEntity<List<ClaimResponseDTO>> getClaimsByPolicyId(@PathVariable Long policyId) {
        return ResponseEntity.ok(insuranceService.getClaimsByPolicyId(policyId));
    }

    @PutMapping("/claims/{id}/status")
    public ResponseEntity<ClaimResponseDTO> updateClaimStatus(
            @PathVariable Long id,
            @RequestParam ClaimStatus status,
            @RequestParam(required = false) BigDecimal amountApproved) {
        return ResponseEntity.ok(insuranceService.updateClaimStatus(id, status, amountApproved));
    }
}
