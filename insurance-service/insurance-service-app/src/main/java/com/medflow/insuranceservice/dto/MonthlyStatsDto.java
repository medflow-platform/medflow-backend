package com.medflow.insuranceservice.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MonthlyStatsDto {
    private String month;
    private long totalClaims;
    private long approved;
    private long rejected;
    private long pending;
    private double totalAmount;
}
