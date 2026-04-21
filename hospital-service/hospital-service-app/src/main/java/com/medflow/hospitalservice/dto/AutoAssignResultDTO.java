package com.medflow.hospitalservice.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * DTO for the API response to the client after auto-assignment completes
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AutoAssignResultDTO {

    /**
     * Status of the auto-assignment operation (SUCCESS or FAILURE)
     */
    private String status;

    /**
     * List of assignments that were saved to the database
     */
    private List<AssignmentDTO> assignments;

    /**
     * Error message if status is FAILURE
     */
    private String errorMessage;

    /**
     * Count of rooms with no staff assignment (alerts created)
     */
    private int alertsCreated;

    /**
     * Message describing the result
     */
    private String message;

    /**
     * Whether all critical issues were resolved after the fix
     */
    private boolean issuesResolved;

    /**
     * Number of remaining critical issues after the fix
     */
    private int criticalIssuesCount;
}
