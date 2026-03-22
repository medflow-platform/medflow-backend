package com.medflow.hospitalservice.dto;

import com.medflow.hospitalservice.entity.enums.BedStatus;
import jakarta.validation.constraints.NotBlank;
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

    private BedStatus status;
    private UUID roomId;
}
