package com.medflow.insuranceservice.dto;

import com.medflow.insuranceservice.entity.enums.CareType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CoverageRuleDto {
    private Long id;
    private String insuranceCompanyCode;
    private CareType careType;
    private BigDecimal coveragePercentage;
    private BigDecimal maxCoverageAmount;
}
