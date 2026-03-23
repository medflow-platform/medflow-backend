package com.medflow.insuranceservice.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
public class ClaimRequestDTO {

    @NotNull(message = "Policy ID must not be null")
    private Long policyId;

    @NotNull(message = "Consultation ID must not be null")
    private Long consultationId;

    @NotNull(message = "Amount claimed must not be null")
    @DecimalMin(value = "0.01", message = "Amount must be greater than zero")
    private BigDecimal amountClaimed;

    @NotNull(message = "Claim date must not be null")
    private LocalDateTime claimDate;
}
