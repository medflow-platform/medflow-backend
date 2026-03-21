package com.medflow.dmrservice.service;

import com.medflow.dmrservice.dto.ConsultationRequestDTO;
import com.medflow.dmrservice.dto.ConsultationResponseDTO;
import com.medflow.dmrservice.dto.PrescriptionDTO;
import com.medflow.dmrservice.entity.enums.ConsultationStatus;

import java.util.List;

public interface ConsultationService {
    ConsultationResponseDTO createConsultation(ConsultationRequestDTO requestDTO);
    ConsultationResponseDTO getConsultationById(Long id);
    List<ConsultationResponseDTO> getConsultationsByDoctorId(Long doctorId);
    List<ConsultationResponseDTO> getConsultationsByPatientId(Long patientId);
    ConsultationResponseDTO updateConsultationStatus(Long id, ConsultationStatus status);
    ConsultationResponseDTO addPrescription(Long consultationId, PrescriptionDTO prescriptionDTO);
}
