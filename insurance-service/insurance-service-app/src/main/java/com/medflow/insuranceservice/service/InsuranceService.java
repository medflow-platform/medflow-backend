package com.medflow.insuranceservice.service;

import com.medflow.insuranceservice.dto.ClaimRequestDTO;
import com.medflow.insuranceservice.dto.ClaimResponseDTO;
import com.medflow.insuranceservice.dto.PolicyCreateDTO;
import com.medflow.insuranceservice.dto.PolicyResponseDTO;
import com.medflow.insuranceservice.entity.enums.ClaimStatus;

import java.math.BigDecimal;
import java.util.List;

public interface InsuranceService {
    PolicyResponseDTO registerPolicy(PolicyCreateDTO createDTO);
    List<PolicyResponseDTO> getPoliciesByPatientId(Long patientId);
    PolicyResponseDTO getPolicyById(Long id);
    
    ClaimResponseDTO submitClaim(ClaimRequestDTO requestDTO);
    List<ClaimResponseDTO> getClaimsByPolicyId(Long policyId);
    ClaimResponseDTO updateClaimStatus(Long id, ClaimStatus status, BigDecimal amountApproved);
}
