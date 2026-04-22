package com.medflow.dmrservice.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.UUID;

@Data
public class AppendConsultationTranscriptRequest {
    @NotNull
    private UUID actorId;

    private String speaker;

    @NotBlank
    private String text;
}
