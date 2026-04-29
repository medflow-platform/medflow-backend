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
public class YearlyGainsDto {
    private int year;
    private String insuranceCompany;
    private BigDecimal totalAllocatedBudgets;
    private BigDecimal totalUsedBudgets;
    private BigDecimal totalGains;
}
