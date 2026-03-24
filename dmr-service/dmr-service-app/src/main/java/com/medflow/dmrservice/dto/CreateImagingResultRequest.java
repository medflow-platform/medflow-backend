package com.medflow.dmrservice.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.UUID;

@Data
public class CreateImagingResultRequest {

    @NotNull
    private UUID imagingRequestId;

    @NotNull
    private UUID doctorId;

    @NotBlank
    private String resultText;

    @NotNull
    private LocalDateTime resultDate;
}
