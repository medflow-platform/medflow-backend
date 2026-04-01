package com.medflow.dmrservice.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class UpdateLabRequestRequest {
    @NotBlank
    private String testType;

    private String notes;
}
