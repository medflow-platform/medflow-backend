package com.medflow.dmrservice.dto;

import lombok.Builder;
import lombok.Value;

import java.time.LocalDateTime;
import java.util.UUID;

@Value
@Builder
public class MedicalCaseDetailItemResponse {
    UUID id;
    UUID doctorId;
    String type;
    String name;
    String involvedPersonnel;
    String additionalInfo;
    LocalDateTime date;
}
