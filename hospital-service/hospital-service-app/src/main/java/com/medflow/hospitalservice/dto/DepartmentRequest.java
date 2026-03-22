package com.medflow.hospitalservice.dto;

import com.medflow.hospitalservice.entity.enums.DepartmentStatus;
import jakarta.validation.constraints.NotBlank;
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
public class DepartmentRequest {

    @NotBlank(message = "Department name is required")
    private String name;

    private String description;
    @NotNull(message = "Department status is required")
    private DepartmentStatus status;

    @NotNull(message = "Hospital ID is required")
    private UUID hospitalId;
}
