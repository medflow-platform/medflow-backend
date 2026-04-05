package com.medflow.appointmentservice.dto;

import lombok.Data;

import java.time.LocalDateTime;
import java.util.UUID;


@Data
public class AppointmentDTO {
    private Long id;
    private Long idAp;
    private UUID idPatient;
    private String patientName;
    private UUID idDoctor;
    private UUID idLabo;
    private String type;
    private String status;
    private LocalDateTime scheduledAt;
    private LocalDateTime createdAt;
    private PreconsultationDTO preconsultation;
}