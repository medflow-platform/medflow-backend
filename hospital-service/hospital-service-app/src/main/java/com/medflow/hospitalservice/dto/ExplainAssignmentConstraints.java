package com.medflow.hospitalservice.dto;

import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ExplainAssignmentConstraints {

    @NotNull(message = "minNursePerRoom is required")
    private Integer minNursePerRoom;

    @NotNull(message = "maxDoctorPerRoom is required")
    private Integer maxDoctorPerRoom;

    @NotNull(message = "maxNursePerRoom is required")
    private Integer maxNursePerRoom;

    @NotNull(message = "maxAssignmentsPerStaff is required")
    private Integer maxAssignmentsPerStaff;

    @NotNull(message = "departmentMatchRequired is required")
    private Boolean departmentMatchRequired;
}