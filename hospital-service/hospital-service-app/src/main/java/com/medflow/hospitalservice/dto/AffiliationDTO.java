package com.medflow.hospitalservice.dto;

import com.medflow.hospitalservice.entity.enums.AffiliationStatus;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
public class AffiliationDTO {

    private Long id;

    @NotNull(message = "Hospital ID must not be null")
    private Long hospitalId;

    @NotNull(message = "Doctor ID must not be null")
    private Long doctorId;

    @NotNull(message = "Department ID must not be null")
    private Long departmentId;

    @NotNull(message = "Joined date is required")
    private LocalDate joinedDate;

    private AffiliationStatus status;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
