package com.medflow.consultationservice.service.impl;

import com.medflow.consultationservice.dto.ConsultationRequestDTO;
import com.medflow.consultationservice.dto.ConsultationResponseDTO;
import com.medflow.consultationservice.dto.DiagnosisDTO;
import com.medflow.consultationservice.dto.PrescriptionDTO;
import com.medflow.consultationservice.entity.Consultation;
import com.medflow.consultationservice.entity.Diagnosis;
import com.medflow.consultationservice.entity.Prescription;
import com.medflow.consultationservice.entity.enums.ConsultationStatus;
import com.medflow.consultationservice.exception.ResourceNotFoundException;
import com.medflow.consultationservice.repository.ConsultationRepository;
import com.medflow.consultationservice.repository.PrescriptionRepository;
import com.medflow.consultationservice.service.ConsultationService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ConsultationServiceImpl implements ConsultationService {

    private final ConsultationRepository consultationRepository;
    private final PrescriptionRepository prescriptionRepository;

    @Override
    @Transactional
    public ConsultationResponseDTO createConsultation(ConsultationRequestDTO requestDTO) {
        Consultation consultation = Consultation.builder()
                .doctorId(requestDTO.getDoctorId())
                .patientId(requestDTO.getPatientId())
                .appointmentId(requestDTO.getAppointmentId())
                .consultationDate(requestDTO.getConsultationDate())
                .status(ConsultationStatus.SCHEDULED)
                .notes(requestDTO.getNotes())
                .build();
        
        Consultation saved = consultationRepository.save(consultation);
        return mapToDTO(saved);
    }

    @Override
    public ConsultationResponseDTO getConsultationById(Long id) {
        Consultation consultation = consultationRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Consultation not found with id: " + id));
        return mapToDTO(consultation);
    }

    @Override
    public List<ConsultationResponseDTO> getConsultationsByDoctorId(Long doctorId) {
        return consultationRepository.findByDoctorId(doctorId).stream()
                .map(this::mapToDTO)
                .collect(Collectors.toList());
    }

    @Override
    public List<ConsultationResponseDTO> getConsultationsByPatientId(Long patientId) {
        return consultationRepository.findByPatientId(patientId).stream()
                .map(this::mapToDTO)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional
    public ConsultationResponseDTO updateConsultationStatus(Long id, ConsultationStatus status) {
        Consultation consultation = consultationRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Consultation not found with id: " + id));
        consultation.setStatus(status);
        return mapToDTO(consultationRepository.save(consultation));
    }

    @Override
    @Transactional
    public ConsultationResponseDTO addPrescription(Long consultationId, PrescriptionDTO prescriptionDTO) {
        Consultation consultation = consultationRepository.findById(consultationId)
                .orElseThrow(() -> new ResourceNotFoundException("Consultation not found with id: " + consultationId));
        
        Prescription prescription = Prescription.builder()
                .consultation(consultation)
                .medicationName(prescriptionDTO.getMedicationName())
                .dosage(prescriptionDTO.getDosage())
                .duration(prescriptionDTO.getDuration())
                .instructions(prescriptionDTO.getInstructions())
                .build();
                
        consultation.getPrescriptions().add(prescription);
        return mapToDTO(consultationRepository.save(consultation));
    }

    private ConsultationResponseDTO mapToDTO(Consultation consultation) {
        ConsultationResponseDTO dto = new ConsultationResponseDTO();
        dto.setId(consultation.getId());
        dto.setDoctorId(consultation.getDoctorId());
        dto.setPatientId(consultation.getPatientId());
        dto.setAppointmentId(consultation.getAppointmentId());
        dto.setConsultationDate(consultation.getConsultationDate());
        dto.setStatus(consultation.getStatus());
        dto.setNotes(consultation.getNotes());
        dto.setCreatedAt(consultation.getCreatedAt());
        dto.setUpdatedAt(consultation.getUpdatedAt());
        
        if (consultation.getPrescriptions() != null) {
            dto.setPrescriptions(consultation.getPrescriptions().stream().map(p -> {
                PrescriptionDTO pDto = new PrescriptionDTO();
                pDto.setId(p.getId());
                pDto.setMedicationName(p.getMedicationName());
                pDto.setDosage(p.getDosage());
                pDto.setDuration(p.getDuration());
                pDto.setInstructions(p.getInstructions());
                return pDto;
            }).collect(Collectors.toList()));
        }
        
        if (consultation.getDiagnoses() != null) {
            dto.setDiagnoses(consultation.getDiagnoses().stream().map(d -> {
                DiagnosisDTO dDto = new DiagnosisDTO();
                dDto.setId(d.getId());
                dDto.setDiseaseCode(d.getDiseaseCode());
                dDto.setDescription(d.getDescription());
                return dDto;
            }).collect(Collectors.toList()));
        }
        
        return dto;
    }
}
