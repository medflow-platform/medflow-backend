package com.medflow.hospitalservice.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.medflow.hospitalservice.entity.enums.RoomType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * DTO for individual room data sent to Python optimization engine
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RoomAssignmentDTO {

    private String id;

    @JsonProperty("department_id")
    private String departmentId;

    @JsonProperty("required_doctors")
    private int requiredDoctors;

    @JsonProperty("required_nurses")
    private int requiredNurses;

    @JsonProperty("assigned_staff_ids")
    private List<String> assignedStaffIds;

    private RoomType type;
}
