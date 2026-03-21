package com.medflow.consultationservice.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class DiagnosisDTO {

    private Long id;

    @NotBlank(message = "Disease code is required")
    private String diseaseCode;

    @NotBlank(message = "Description is required")
    private String description;
}
