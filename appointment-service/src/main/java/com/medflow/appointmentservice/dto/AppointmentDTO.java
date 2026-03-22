package com.medflow.appointmentservice.dto;

import lombok.Data;

import java.time.LocalDateTime;


@Data
public class AppointmentDTO {
    private Long idAp;
    private Long idPatient;
    private Long idDoctor;
    private Long idLabo;
    private String type;
    private String status;
    private LocalDateTime scheduledAt;
    private LocalDateTime createdAt;
    private PreconsultationDTO preconsultation;
}