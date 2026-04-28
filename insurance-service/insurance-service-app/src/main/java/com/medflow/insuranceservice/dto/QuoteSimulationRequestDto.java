package com.medflow.insuranceservice.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class QuoteSimulationRequestDto {
    private String patientId;
    private String patientName;
    private Integer age;
    private Double bmi;
    private Boolean smoker;
    private String chronicConditions;
}