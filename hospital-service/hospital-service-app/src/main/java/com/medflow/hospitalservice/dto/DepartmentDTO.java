package com.medflow.hospitalservice.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class DepartmentDTO {

    private Long id;

    @NotNull(message = "Hospital ID must not be null")
    private Long hospitalId;

    @NotBlank(message = "Name is required")
    private String name;

    private String description;
    
    private Long headDoctorId;
}
