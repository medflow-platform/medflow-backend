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
public class GlobalAssignmentIssueItem {

    private String who;

    private String where;

    private String what;

    private String currentValue;

    private String expectedValue;

    private List<String> staffNames;
}