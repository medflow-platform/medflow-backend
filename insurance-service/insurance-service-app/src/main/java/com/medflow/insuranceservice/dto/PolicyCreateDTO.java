package com.medflow.insuranceservice.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.time.LocalDate;

@Data
public class PolicyCreateDTO {

    @NotNull(message = "Patient ID must not be null")
    private Long patientId;

    @NotNull(message = "Insurance Provider ID must not be null")
    private Long insuranceProviderId;

    @NotBlank(message = "Policy number is required")
    private String policyNumber;

    @NotBlank(message = "Coverage type is required")
    private String coverageType;

    @NotNull(message = "Valid from date is required")
    private LocalDate validFrom;

    @NotNull(message = "Valid until date is required")
    private LocalDate validUntil;
}
