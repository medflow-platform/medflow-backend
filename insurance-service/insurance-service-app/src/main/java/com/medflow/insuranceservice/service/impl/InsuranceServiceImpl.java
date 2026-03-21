package com.medflow.insuranceservice.service.impl;

import com.medflow.insuranceservice.dto.ClaimRequestDTO;
import com.medflow.insuranceservice.dto.ClaimResponseDTO;
import com.medflow.insuranceservice.dto.PolicyCreateDTO;
import com.medflow.insuranceservice.dto.PolicyResponseDTO;
import com.medflow.insuranceservice.entity.Claim;
import com.medflow.insuranceservice.entity.InsurancePolicy;
import com.medflow.insuranceservice.entity.enums.ClaimStatus;
import com.medflow.insuranceservice.exception.ResourceNotFoundException;
import com.medflow.insuranceservice.repository.ClaimRepository;
import com.medflow.insuranceservice.repository.InsurancePolicyRepository;
import com.medflow.insuranceservice.service.InsuranceService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class InsuranceServiceImpl implements InsuranceService {

    private final InsurancePolicyRepository policyRepository;
    private final ClaimRepository claimRepository;

    @Override
    @Transactional
    public PolicyResponseDTO registerPolicy(PolicyCreateDTO createDTO) {
        InsurancePolicy policy = InsurancePolicy.builder()
                .patientId(createDTO.getPatientId())
                .insuranceProviderId(createDTO.getInsuranceProviderId())
                .policyNumber(createDTO.getPolicyNumber())
                .coverageType(createDTO.getCoverageType())
                .validFrom(createDTO.getValidFrom())
                .validUntil(createDTO.getValidUntil())
                .isActive(true)
                .build();
                
        return mapPolicyToDTO(policyRepository.save(policy));
    }

    @Override
    public List<PolicyResponseDTO> getPoliciesByPatientId(Long patientId) {
        return policyRepository.findByPatientId(patientId).stream()
                .map(this::mapPolicyToDTO)
                .collect(Collectors.toList());
    }

    @Override
    public PolicyResponseDTO getPolicyById(Long id) {
        InsurancePolicy policy = policyRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Policy not found with id: " + id));
        return mapPolicyToDTO(policy);
    }

    @Override
    @Transactional
    public ClaimResponseDTO submitClaim(ClaimRequestDTO requestDTO) {
        InsurancePolicy policy = policyRepository.findById(requestDTO.getPolicyId())
                .orElseThrow(() -> new ResourceNotFoundException("Policy not found with id: " + requestDTO.getPolicyId()));
                
        Claim claim = Claim.builder()
                .policy(policy)
                .consultationId(requestDTO.getConsultationId())
                .amountClaimed(requestDTO.getAmountClaimed())
                .amountApproved(BigDecimal.ZERO)
                .claimDate(requestDTO.getClaimDate())
                .status(ClaimStatus.PENDING)
                .build();
                
        return mapClaimToDTO(claimRepository.save(claim));
    }

    @Override
    public List<ClaimResponseDTO> getClaimsByPolicyId(Long policyId) {
        return claimRepository.findByPolicyId(policyId).stream()
                .map(this::mapClaimToDTO)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional
    public ClaimResponseDTO updateClaimStatus(Long id, ClaimStatus status, BigDecimal amountApproved) {
        Claim claim = claimRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Claim not found with id: " + id));
                
        claim.setStatus(status);
        if (amountApproved != null && status == ClaimStatus.APPROVED || status == ClaimStatus.PAID) {
            claim.setAmountApproved(amountApproved);
        }
        
        return mapClaimToDTO(claimRepository.save(claim));
    }

    private PolicyResponseDTO mapPolicyToDTO(InsurancePolicy policy) {
        PolicyResponseDTO dto = new PolicyResponseDTO();
        dto.setId(policy.getId());
        dto.setPatientId(policy.getPatientId());
        dto.setInsuranceProviderId(policy.getInsuranceProviderId());
        dto.setPolicyNumber(policy.getPolicyNumber());
        dto.setCoverageType(policy.getCoverageType());
        dto.setValidFrom(policy.getValidFrom());
        dto.setValidUntil(policy.getValidUntil());
        dto.setIsActive(policy.getIsActive());
        dto.setCreatedAt(policy.getCreatedAt());
        dto.setUpdatedAt(policy.getUpdatedAt());
        return dto;
    }

    private ClaimResponseDTO mapClaimToDTO(Claim claim) {
        ClaimResponseDTO dto = new ClaimResponseDTO();
        dto.setId(claim.getId());
        dto.setPolicyId(claim.getPolicy().getId());
        dto.setConsultationId(claim.getConsultationId());
        dto.setAmountClaimed(claim.getAmountClaimed());
        dto.setAmountApproved(claim.getAmountApproved());
        dto.setStatus(claim.getStatus());
        dto.setClaimDate(claim.getClaimDate());
        dto.setCreatedAt(claim.getCreatedAt());
        dto.setUpdatedAt(claim.getUpdatedAt());
        return dto;
    }
}
