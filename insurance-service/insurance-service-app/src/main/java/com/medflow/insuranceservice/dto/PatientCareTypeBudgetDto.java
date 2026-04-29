package com.medflow.insuranceservice.dto;

import com.medflow.insuranceservice.entity.enums.CareType;
import lombok.*;

import java.math.BigDecimal;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PatientCareTypeBudgetDto {
    private CareType careType;
    private BigDecimal allocatedLimit;
    private BigDecimal usedAmount;
}
