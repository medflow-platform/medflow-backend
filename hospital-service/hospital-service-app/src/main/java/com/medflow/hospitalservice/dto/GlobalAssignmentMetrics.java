package com.medflow.hospitalservice.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class GlobalAssignmentMetrics {

    private int totalStaff;

    private int totalRooms;

    private int assignedStaff;

    private int unassignedStaff;

    private int roomsWithoutNurses;

    private int overloadedStaff;
}
