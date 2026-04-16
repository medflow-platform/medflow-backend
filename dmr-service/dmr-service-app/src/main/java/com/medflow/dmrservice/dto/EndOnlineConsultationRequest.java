package com.medflow.dmrservice.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.UUID;

@Data
public class EndOnlineConsultationRequest {
    @NotNull
    private UUID doctorId;

    private String transcript;

    private String notes;

    private Boolean generateSoapDraft;
}
