package com.medflow.hospitalservice.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.UUID;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AdminDepartmentListResponse {
    private boolean globalScope;
    private UUID selectedHospitalId;
    private String selectedHospitalName;
    private Integer totalDepartments;
    private List<AdminDepartmentListItem> departments;
}
