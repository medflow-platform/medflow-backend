package com.medflow.consultationservice.service;

import com.medflow.consultationservice.dto.ConsultationRequestDTO;
import com.medflow.consultationservice.dto.ConsultationResponseDTO;
import com.medflow.consultationservice.dto.PrescriptionDTO;
import com.medflow.consultationservice.entity.enums.ConsultationStatus;

import java.util.List;

public interface ConsultationService {
    ConsultationResponseDTO createConsultation(ConsultationRequestDTO requestDTO);
    ConsultationResponseDTO getConsultationById(Long id);
    List<ConsultationResponseDTO> getConsultationsByDoctorId(Long doctorId);
    List<ConsultationResponseDTO> getConsultationsByPatientId(Long patientId);
    ConsultationResponseDTO updateConsultationStatus(Long id, ConsultationStatus status);
    ConsultationResponseDTO addPrescription(Long consultationId, PrescriptionDTO prescriptionDTO);
}
