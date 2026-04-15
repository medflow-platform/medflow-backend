package com.medflow.hospitalservice.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AdminDashboardHospitalSummary {

    private UUID hospitalId;
    private String hospitalName;
    private long staffCount;
    private long departmentCount;
    private long roomCount;
    private long bedCount;
}
