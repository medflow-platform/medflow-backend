package com.medflow.appointmentservice.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.time.DayOfWeek;
import java.time.LocalTime;

@Data
public class AvailabilityDTO {

    private Long id;

    @NotNull(message = "Doctor ID must not be null")
    private Long doctorId;

    @NotNull(message = "Day of week must not be null")
    private DayOfWeek dayOfWeek;

    @NotNull(message = "Start time must not be null")
    private LocalTime startTime;

    @NotNull(message = "End time must not be null")
    private LocalTime endTime;

    @NotNull(message = "Availability status must not be null")
    private Boolean isAvailable;
}
