package com.medflow.appointmentservice.dto;

import lombok.Data;

import java.util.UUID;

@Data
public class PreconQuestionDTO {
    private Long id;
    private String question;
    private String response;
    private UUID patientId;
}