package com.medflow.insuranceservice.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class OcrResultDto {
    private boolean verified;
    private double confidenceScore;
    private BigDecimal extractedAmount;
    private String extractedCareType;
    private LocalDate extractedDate;
    private String analysisNotes;
    private String fileUrl;
    private String extractedDescription;
    private String extractedDoctorName;
}
