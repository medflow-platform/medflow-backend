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
        
        // Rule 1: Exact duplication logic
        LocalDateTime offset48 = LocalDateTime.now().minusHours(48);
        boolean duplicate = claimRepository.existsByPatientIdAndDoctorIdAndAmountAndCreatedAtAfter(
                claim.getPatientId(), claim.getDoctorId(), claim.getAmount(), offset48);
        
        if (duplicate) {
            return "FRAUD ALERT: Double Billing. Exact same amount from same doctor to same patient within 48h.";
        }

        // Rule 2: High amounts needing manual overview
        if (claim.getAmount().compareTo(new BigDecimal("1000")) > 0) {
            if ("GENERAL".equalsIgnoreCase(claim.getCareType() != null ? claim.getCareType().name() : "")) {
                return "FRAUD/POLICY ALERT: Extremely high consultation fee for general care (>" + claim.getAmount() + " TND). Manual review required.";
            }
        }

        // Rule 3: GenAI Medical Coding & Treatment Mismatch Analysis
        String genAiWarning = genAiMedicalValidationService.validateMedicalTreatmentAndCost(
                claim.getDescription(),
                claim.getCareType() != null ? claim.getCareType().name() : null,
                claim.getAmount()
        );
        if (genAiWarning != null) {
            log.warn("GenAI Medical Mismatch detected for claim by doctor {}: {}", claim.getDoctorId(), genAiWarning);
            return genAiWarning;
        }

        return null;
    }
}
