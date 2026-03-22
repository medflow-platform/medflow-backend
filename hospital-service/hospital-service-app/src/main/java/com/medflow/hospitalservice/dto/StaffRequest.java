package com.medflow.hospitalservice.dto;

import com.medflow.hospitalservice.entity.enums.EmploymentType;
import com.medflow.hospitalservice.entity.enums.StaffRole;
import com.medflow.hospitalservice.entity.enums.StaffStatus;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class StaffRequest {

    @NotNull(message = "User ID is required")
    private UUID userId;

    @NotNull(message = "Hospital ID is required")
    private UUID hospitalId;

    private UUID departmentId;
    @NotNull(message = "Staff role is required")
    private StaffRole role;

    @NotNull(message = "Employment type is required")
    private EmploymentType employmentType;

    @NotNull(message = "Staff status is required")
    private StaffStatus status;
}
