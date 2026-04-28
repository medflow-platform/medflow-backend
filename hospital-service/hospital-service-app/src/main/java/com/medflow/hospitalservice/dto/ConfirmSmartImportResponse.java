package com.medflow.hospitalservice.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ConfirmSmartImportResponse {
    private Boolean success;
    private String message;
    private Integer floorsCreated;
    private Integer roomsCreated;
    private Integer bedsCreated;
}
