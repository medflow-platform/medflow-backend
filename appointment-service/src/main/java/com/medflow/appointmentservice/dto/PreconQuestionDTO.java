package com.medflow.appointmentservice.dto;

import lombok.Data;

@Data
public class PreconQuestionDTO {
    private Long id;
    private String question;
    private String response;
    private Long patientId;
}