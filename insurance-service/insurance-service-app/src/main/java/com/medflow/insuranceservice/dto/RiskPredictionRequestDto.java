package com.medflow.insuranceservice.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RiskPredictionRequestDto {
    private Integer age;
    private Double bmi;
    private Boolean smoker;
    private Double medicalHistoryScore;
    private Integer preExistingConditions;
}
