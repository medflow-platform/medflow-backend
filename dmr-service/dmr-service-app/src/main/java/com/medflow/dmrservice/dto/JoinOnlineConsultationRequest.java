package com.medflow.dmrservice.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.UUID;

@Data
public class JoinOnlineConsultationRequest {
    @NotNull
    private UUID patientId;
}
