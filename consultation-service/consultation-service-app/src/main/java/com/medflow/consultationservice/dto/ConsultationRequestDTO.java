package com.medflow.consultationservice.dto;

import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.time.LocalDateTime;

@Data
public class ConsultationRequestDTO {

    @NotNull(message = "Doctor ID must not be null")
    private Long doctorId;

    @NotNull(message = "Patient ID must not be null")
    private Long patientId;

    private Long appointmentId;

    @NotNull(message = "Consultation date must not be null")
    @FutureOrPresent(message = "Consultation date cannot be in the past")
    private LocalDateTime consultationDate;

    private String notes;
}
