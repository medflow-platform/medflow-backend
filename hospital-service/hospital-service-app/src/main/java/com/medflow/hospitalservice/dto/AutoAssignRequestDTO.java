package com.medflow.hospitalservice.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * DTO for sending staff and room data to Python optimization engine
 * This is sent as the request body to the Python OR-Tools microservice
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AutoAssignRequestDTO {

    /**
     * List of available staff members with their current load and capacity
     */
    private List<StaffAssignmentDTO> staff;

    /**
     * List of rooms that need staff assignment
     */
    private List<RoomAssignmentDTO> rooms;
}
