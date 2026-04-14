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
public class AssignmentExplanationResponse {

    private AssignmentExplanationStaffSummary staff;

    private AssignmentExplanationAssignmentSummary assignment;

    private AssignmentExplanationEvaluation evaluation;

    private List<AssignmentExplanationReason> reasons;

    private List<AssignmentExplanationRisk> risks;

    private List<AssignmentExplanationRecommendation> recommendations;
}
