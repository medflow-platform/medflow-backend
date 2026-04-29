package com.medflow.hospitalservice.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SmartImportExtractResponse {
    private Boolean success;
    private String fileName;
    private List<ExtractedFloorDTO> floors;
    private Integer totalRooms;
    private Double processingTime;
    private List<UnassignedTextDTO> unassignedTexts;
}
