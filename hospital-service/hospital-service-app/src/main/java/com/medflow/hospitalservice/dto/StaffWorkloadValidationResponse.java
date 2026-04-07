package com.medflow.hospitalservice.dto;

import com.medflow.hospitalservice.entity.enums.StaffRole;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class StaffWorkloadValidationResponse {

    public enum ValidationStatus {
        OK,
        WARNING,
        BLOCKED
    }

    private ValidationStatus status;
    private String message;
    private StaffRole role;
    private int currentLoad;
    private int projectedLoad;
    private int recommendedLoad;
    private int maxLoad;
}
