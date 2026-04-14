package com.medflow.hospitalservice.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ExplainAssignmentRequest {

    @NotEmpty(message = "assignments are required")
    @Valid
    private List<ExplainAssignmentAssignment> assignments;

    @NotEmpty(message = "staff is required")
    @Valid
    private List<ExplainAssignmentStaff> staff;

    @NotEmpty(message = "rooms are required")
    @Valid
    private List<ExplainAssignmentRoom> rooms;

    @NotNull(message = "constraints are required")
    @Valid
    private ExplainAssignmentConstraints constraints;
}