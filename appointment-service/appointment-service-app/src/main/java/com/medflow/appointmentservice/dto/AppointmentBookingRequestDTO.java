package com.medflow.appointmentservice.dto;

import com.medflow.appointmentservice.entity.enums.AppointmentType;
import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalTime;

@Data
public class AppointmentBookingRequestDTO {

    @NotNull(message = "Patient ID must not be null")
    private Long patientId;

    @NotNull(message = "Doctor ID must not be null")
    private Long doctorId;

    private Long hospitalId;

    @NotNull(message = "Appointment date must not be null")
    @Future(message = "Date must be in the future")
    private LocalDate appointmentDate;

    @NotNull(message = "Start time must not be null")
    private LocalTime startTime;

    @NotNull(message = "End time must not be null")
    private LocalTime endTime;

    @NotNull(message = "Appointment type must not be null")
    private AppointmentType type;

    private String reason;
}
