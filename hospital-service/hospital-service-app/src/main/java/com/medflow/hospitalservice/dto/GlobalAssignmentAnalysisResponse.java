package com.medflow.hospitalservice.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class GlobalAssignmentAnalysisResponse {

    private GlobalAssignmentOverallEvaluation overallEvaluation;

    private GlobalAssignmentMetrics metrics;

    private GlobalAssignmentScoreBreakdown scoreBreakdown;

    private List<GlobalAssignmentConstraintCheck> constraintChecks;

    private GlobalAssignmentIssues issues;

    private List<GlobalAssignmentRecommendation> recommendations;
}
