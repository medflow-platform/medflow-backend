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
public class ExplainAssignmentStaff {

    @NotBlank(message = "id is required")
    private String id;

    private String firstName;
    private String lastName;
    private String role;
    private String departmentId;
    private String status;
    private Integer currentLoad;
    private Integer recommendedLoad;
}