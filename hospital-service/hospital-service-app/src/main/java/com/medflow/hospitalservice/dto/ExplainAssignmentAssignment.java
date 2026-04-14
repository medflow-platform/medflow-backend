package com.medflow.hospitalservice.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ExplainAssignmentAssignment {

    @NotBlank(message = "staffId is required")
    private String staffId;

    @NotBlank(message = "roomId is required")
    private String roomId;
}