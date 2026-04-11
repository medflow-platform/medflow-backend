package com.medflow.hospitalservice.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.UUID;

/**
 * DTO representing a single staff-to-room assignment
 * This is returned from the Python optimization engine
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AssignmentDTO {
    @JsonProperty("staff_id")
    private UUID staffId;

    @JsonProperty("room_id")
    private UUID roomId;
}
