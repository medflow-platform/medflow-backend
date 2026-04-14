package com.medflow.hospitalservice.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class GlobalAssignmentScoreBreakdown {

    private int baseScore;

    private int coverageDeduction;

    private int workloadDeduction;

    private int capacityDeduction;

    private int departmentDeduction;

    private int balanceDeduction;

    private int totalDeductions;

    private int finalScore;
}