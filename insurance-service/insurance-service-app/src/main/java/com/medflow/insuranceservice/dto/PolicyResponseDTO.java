package com.medflow.insuranceservice.dto;

import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
public class PolicyResponseDTO {
    private Long id;
    private Long patientId;
    private Long insuranceProviderId;
    private String policyNumber;
    private String coverageType;
    private LocalDate validFrom;
    private LocalDate validUntil;
    private Boolean isActive;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
