package com.medflow.hospitalservice.dto;

import com.medflow.hospitalservice.entity.enums.DepartmentStatus;
import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DepartmentRequest {

    @NotBlank(message = "Department name is required")
    private String name;

    private String description;

    private String color;

    private DepartmentStatus status;
}
