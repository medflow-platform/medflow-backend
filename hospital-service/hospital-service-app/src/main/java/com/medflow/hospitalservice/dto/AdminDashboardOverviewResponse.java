package com.medflow.hospitalservice.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AdminDashboardOverviewResponse {

    private boolean globalScope;
    private UUID selectedHospitalId;
    private String selectedHospitalName;

    private long totalHospitals;
    private long totalStaff;
    private long activeStaff;
    private long totalDepartments;
    private long totalRooms;
    private long totalBeds;

    private List<AdminDashboardHospitalSummary> hospitals;
    private List<AdminDashboardRecentStaffItem> recentStaff;
}
