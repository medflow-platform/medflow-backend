package com.medflow.insuranceservice.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class QuoteSimulationDto {
    private String patientId;
    private String patientName;
    private Integer age;
    private Double bmi;
    private Boolean smoker;
    private String chronicConditions;
    
    private Double expectedClaimsCost;
    private Double profitMargin;
    private String riskCategory;
    private String calculationDetails;
}