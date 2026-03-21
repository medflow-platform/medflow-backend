package com.medflow.insuranceservice.dto;

import com.medflow.insuranceservice.entity.enums.ClaimStatus;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
public class ClaimResponseDTO {
    private Long id;
    private Long policyId;
    private Long consultationId;
    private BigDecimal amountClaimed;
    private BigDecimal amountApproved;
    private ClaimStatus status;
    private LocalDateTime claimDate;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
