package com.medflow.consultationservice.dto;

import com.medflow.consultationservice.entity.enums.ConsultationStatus;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

@Data
public class ConsultationResponseDTO {

    private Long id;
    private Long doctorId;
    private Long patientId;
    private Long appointmentId;
    private LocalDateTime consultationDate;
    private ConsultationStatus status;
    private String notes;
    private List<PrescriptionDTO> prescriptions;
    private List<DiagnosisDTO> diagnoses;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
