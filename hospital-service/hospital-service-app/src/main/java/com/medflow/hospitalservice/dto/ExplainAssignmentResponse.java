package com.medflow.hospitalservice.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ExplainAssignmentResponse {

    private ExplainAssignmentSummary summary;

    private java.util.List<ExplainAssignmentReason> reasons;

    private ExplainAssignmentIssues issues;

    private ExplainAssignmentStats stats;
}