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
public class GlobalAssignmentIssues {

    private List<GlobalAssignmentIssueItem> critical;

    private List<GlobalAssignmentIssueItem> warnings;

    private List<GlobalAssignmentIssueItem> info;
}
