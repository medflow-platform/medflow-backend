package com.medflow.hospitalservice.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * DTO representing the response from the Python optimization engine
 * Contains the optimized staff-to-room assignments
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AutoAssignResponseDTO {

    /**
     * List of optimized staff-to-room assignments
     */
    private List<AssignmentDTO> assignments;
}
