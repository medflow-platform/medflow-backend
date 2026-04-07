package com.medflow.hospitalservice.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class StaffAssignmentResult {
    private String status; // OK, WARNING, BLOCKED
    private String message;
    private List<RoomResponse> assignedRooms;
}
