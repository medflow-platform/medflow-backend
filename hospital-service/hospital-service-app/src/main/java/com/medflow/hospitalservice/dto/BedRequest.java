package com.medflow.hospitalservice.dto;

import com.medflow.hospitalservice.entity.enums.BedStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BedRequest {

    @NotBlank(message = "Bed number is required")
    private String bedNumber;

    @NotNull(message = "Bed status is required")
    private BedStatus status;

    private Double x;
    private Double y;
    private Double width;
    private Double height;

    @NotNull(message = "Room ID is required")
    private UUID roomId;
}
