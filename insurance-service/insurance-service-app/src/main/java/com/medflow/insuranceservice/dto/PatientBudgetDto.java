package com.medflow.insuranceservice.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PatientBudgetDto {
    private String patientId;
    private String patientName;
    private String insuranceCompany;
    private Integer year;
    private BigDecimal totalBudget;
    private BigDecimal usedBudget;
    private BigDecimal remainingBudget;
    private Double usedPercentage;
    private java.util.List<PatientCareTypeBudgetDto> careTypeBudgets;
}
