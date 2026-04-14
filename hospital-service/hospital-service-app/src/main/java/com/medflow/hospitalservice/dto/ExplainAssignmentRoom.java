package com.medflow.hospitalservice.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ExplainAssignmentRoom {

    @NotBlank(message = "id is required")
    private String id;

    private String roomNumber;
    private String type;
    private String status;
    private String departmentId;
    private String departmentName;
    private Integer capacity;
    private Integer requiredDoctors;
    private Integer requiredNurses;
    private Integer assignedStaffCount;
}