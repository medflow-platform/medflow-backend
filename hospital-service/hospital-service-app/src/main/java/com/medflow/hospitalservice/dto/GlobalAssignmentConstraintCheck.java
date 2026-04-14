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
public class GlobalAssignmentConstraintCheck {

    private String name;

    private String status;

    private String room;

    private String currentValue;

    private String allowedValue;

    private List<String> staffNames;

    private String details;
}
