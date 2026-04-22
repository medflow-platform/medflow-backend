package com.medflow.hospitalservice.dto;

import com.medflow.hospitalservice.entity.enums.StaffRole;
import com.medflow.hospitalservice.entity.enums.StaffStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.UUID;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AdminStaffListItem {
    private UUID staffId;
    private UUID userId;
    private String firstName;
    private String lastName;
    private String departmentName;
    private StaffRole role;
    private StaffStatus status;
    private String hospitalName;
    private String shiftSchedule;
}
