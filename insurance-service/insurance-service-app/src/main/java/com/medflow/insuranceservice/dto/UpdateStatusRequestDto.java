package com.medflow.insuranceservice.dto;

import com.medflow.insuranceservice.entity.enums.ClaimStatus;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UpdateStatusRequestDto {

    @NotNull
    private ClaimStatus status;

    private String rejectionReason;
}
