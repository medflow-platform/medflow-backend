package com.medflow.insuranceservice.service;

import com.medflow.insuranceservice.entity.Claim;
import com.medflow.insuranceservice.repository.ClaimRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
@Slf4j
public class FraudDetectionEngine {

    private final ClaimRepository claimRepository;
    private final GenAiMedicalValidationService genAiMedicalValidationService;

    /**
     * Returns a string describing why a claim is flagged as potential fraud, 
     * or null if the claim appears normal.
     */
    public String analyzeClaimForFraud(Claim claim) {
        System.err.println("=== FRAUD DETECTION RUNNING FOR CLAIM: " + claim.getId() + " Amount: " + claim.getAmount() + " ===");
        log.error("CLAIM ID: {}, Amount: {}, CareType: {}", claim.getId(), claim.getAmount(), claim.getCareType());
        
        // Rule 1: DISABLED - was causing false positives for valid repeated treatments
        // LocalDateTime offset12 = LocalDateTime.now().minusHours(12);
        // boolean duplicate = claimRepository.existsByPatientIdAndDoctorIdAndAmountAndCreatedAtAfter(
        //         claim.getPatientId(), claim.getDoctorId(), claim.getAmount(), offset12);
        // log.error("Rule 1 - Duplicate check (12h window): {}", duplicate);
        // if (duplicate) {
        //     return "FRAUD ALERT: Double Billing. Exact same amount from same doctor to same patient within 12h.";
        // }

        // Rule 2: High amounts needing manual overview
        if (claim.getAmount().compareTo(new BigDecimal("2000")) > 0) {
            if ("GENERAL".equalsIgnoreCase(claim.getCareType() != null ? claim.getCareType().name() : "")) {
                log.error("Rule 2 - High amount for GENERAL care");
                return "FRAUD/POLICY ALERT: Extremely high consultation fee for general care (>" + claim.getAmount() + " TND). Manual review required.";
            }
        }

        // Rule 3: GenAI Medical Coding & Treatment Mismatch Analysis
        log.error("Calling GenAI validation...");
        String genAiWarning = genAiMedicalValidationService.validateMedicalTreatmentAndCost(
                claim.getDescription(),
                claim.getCareType() != null ? claim.getCareType().name() : null,
                claim.getAmount()
        );
        log.error("GenAI result: {}", genAiWarning);

        if (genAiWarning != null) {
            log.warn("GenAI Medical Mismatch detected for claim by doctor {}: {}", claim.getDoctorId(), genAiWarning);
            return genAiWarning;
        }

        log.error("No fraud detected - returning null");
        return null;
    }
}
