package com.medflow.hospitalservice.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AdminDashboardRecentStaffItem {

    private UUID staffId;
    private UUID userId;
    private String firstName;
    private String lastName;
    private String role;
    private String status;
    private String hospitalName;
    private LocalDateTime createdAt;
}
