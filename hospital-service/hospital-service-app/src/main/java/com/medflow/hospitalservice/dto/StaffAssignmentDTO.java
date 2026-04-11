package com.medflow.hospitalservice.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * DTO for individual staff data sent to Python optimization engine
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class StaffAssignmentDTO {

    private String id;

    @JsonProperty("role")
    private String role;

    @JsonProperty("department_id")
    private String departmentId;

    @JsonProperty("max_load")
    private int maxLoad;

    @JsonProperty("recommended_load")
    private int recommendedLoad;

    @JsonProperty("current_load")
    private int currentLoad;

    @JsonProperty("task_load")
    private int taskLoad;
}
