package com.medflow.hospitalservice.dto;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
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
public class StaffReassignmentRequest {

    public enum ResourceType {
        ROOM,
        BED
    }

    @NotNull(message = "sourceStaffId is required")
    private UUID sourceStaffId;

    @NotNull(message = "targetStaffId is required")
    private UUID targetStaffId;

    @NotEmpty(message = "resourceIds is required")
    private List<UUID> resourceIds;

    @NotNull(message = "resourceType is required")
    private ResourceType resourceType;
}
