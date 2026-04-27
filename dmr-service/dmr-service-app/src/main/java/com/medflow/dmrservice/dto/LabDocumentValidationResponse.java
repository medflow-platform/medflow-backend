package com.medflow.dmrservice.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LabDocumentValidationResponse {
    private boolean valid;
    private String reason;
    private String extractedText;
    private boolean manuallyOverridden;
}
