package com.medflow.appointmentservice.dto;

import com.medflow.appointmentservice.entity.enums.AppointmentStatus;
import com.medflow.appointmentservice.entity.enums.AppointmentType;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

@Data
public class AppointmentResponseDTO {

    private Long id;
    private Long patientId;
    private Long doctorId;
    private Long hospitalId;
    private LocalDate appointmentDate;
    private LocalTime startTime;
    private LocalTime endTime;
    private AppointmentType type;
    private AppointmentStatus status;
    private String reason;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
