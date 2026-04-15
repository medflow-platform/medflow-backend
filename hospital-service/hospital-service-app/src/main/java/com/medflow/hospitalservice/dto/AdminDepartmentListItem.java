package com.medflow.hospitalservice.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.UUID;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AdminDepartmentListItem {
    private UUID departmentId;
    private String departmentName;
    private String hospitalName;
    private UUID hospitalId;
    private Integer staffCount;
    private Integer patientCount;
    private String loadStatus;
}
