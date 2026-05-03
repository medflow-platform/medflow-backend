package com.medflow.insuranceservice.service;

import com.medflow.insuranceservice.entity.Claim;
import com.medflow.insuranceservice.entity.enums.CareType;
import com.medflow.insuranceservice.repository.ClaimRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class FraudDetectionEngineTest {

    @Mock
    private ClaimRepository claimRepository;

    @Mock
    private GenAiMedicalValidationService genAiService;

    @InjectMocks
    private FraudDetectionEngine fraudDetectionEngine;

    private Claim claim;

    @BeforeEach
    void setUp() {
        claim = Claim.builder()
                .id(1L)
                .patientId("patient-123")
                .doctorId("doctor-456")
                .patientName("John Doe")
                .insuranceCompany("STAR")
                .amount(new BigDecimal("150"))
                .careType(CareType.GENERAL)
                .description("Routine checkup")
                .build();
    }

    @Test
    void analyzeClaimForFraud_duplicateBilling_shouldFlag() {
        when(claimRepository.existsByPatientIdAndDoctorIdAndAmountAndCreatedAtAfter(
                anyString(), anyString(), any(), any(LocalDateTime.class)))
                .thenReturn(true);

        String result = fraudDetectionEngine.analyzeClaimForFraud(claim);

        assertNotNull(result);
        assertTrue(result.contains("Double Billing"));
    }

    @Test
    void analyzeClaimForFraud_highGeneralAmount_shouldFlag() {
        when(claimRepository.existsByPatientIdAndDoctorIdAndAmountAndCreatedAtAfter(
                anyString(), anyString(), any(), any(LocalDateTime.class)))
                .thenReturn(false);
        claim.setAmount(new BigDecimal("1500"));
        claim.setCareType(CareType.GENERAL);

        String result = fraudDetectionEngine.analyzeClaimForFraud(claim);

        assertNotNull(result);
        assertTrue(result.contains("high consultation fee"));
    }

    @Test
    void analyzeClaimForFraud_normalClaim_shouldReturnNull() {
        when(claimRepository.existsByPatientIdAndDoctorIdAndAmountAndCreatedAtAfter(
                anyString(), anyString(), any(), any(LocalDateTime.class)))
                .thenReturn(false);
        when(genAiService.validateMedicalTreatmentAndCost(anyString(), anyString(), any()))
                .thenReturn(null);

        String result = fraudDetectionEngine.analyzeClaimForFraud(claim);

        assertNull(result);
    }

    @Test
    void analyzeClaimForFraud_genAiMismatch_shouldFlag() {
        when(claimRepository.existsByPatientIdAndDoctorIdAndAmountAndCreatedAtAfter(
                anyString(), anyString(), any(), any(LocalDateTime.class)))
                .thenReturn(false);
        when(genAiService.validateMedicalTreatmentAndCost(anyString(), anyString(), any()))
                .thenReturn("AI detected suspicious billing");

        String result = fraudDetectionEngine.analyzeClaimForFraud(claim);

        assertNotNull(result);
        assertTrue(result.contains("suspicious billing"));
    }
}
