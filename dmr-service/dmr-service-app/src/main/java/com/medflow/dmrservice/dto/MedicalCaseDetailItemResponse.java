package com.medflow.dmrservice.dto;

import lombok.Builder;
import lombok.Value;

import java.time.LocalDateTime;

@Value
@Builder
public class MedicalCaseDetailItemResponse {
    String type;
    String name;
    String involvedPersonnel;
    String additionalInfo;
    LocalDateTime date;
}
