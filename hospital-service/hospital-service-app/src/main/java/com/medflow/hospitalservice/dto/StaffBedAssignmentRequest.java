package com.medflow.hospitalservice.dto;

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
public class StaffBedAssignmentRequest {
    @NotNull(message = "Bed IDs cannot be null")
    private List<UUID> bedIds;
}
