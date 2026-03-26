package com.medflow.dmrservice.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.UUID;

@Data
public class UpdateImagingRequestRequest {
    @NotNull
    private UUID doctorId;

    @NotBlank
    private String imagingType;

    private String notes;
}
