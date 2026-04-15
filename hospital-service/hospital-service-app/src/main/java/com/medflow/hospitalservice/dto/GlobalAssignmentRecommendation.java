package com.medflow.hospitalservice.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class GlobalAssignmentRecommendation {

    private String action;

    private String target;

    private String reason;

    private String priority;

    private String expectedImpact;

    private String actionType;

    private String staffId;

    private String fromRoomId;

    private String toRoomId;

    private String staffName;

    private String fromRoomName;

    private String toRoomName;

    private String linkedIssue;
}
