package com.medflow.consultationservice.controller;

import com.medflow.consultationservice.dto.ConsultationRequestDTO;
import com.medflow.consultationservice.dto.ConsultationResponseDTO;
import com.medflow.consultationservice.dto.PrescriptionDTO;
import com.medflow.consultationservice.entity.enums.ConsultationStatus;
import com.medflow.consultationservice.service.ConsultationService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/consultations")
@RequiredArgsConstructor
public class ConsultationController {

    private final ConsultationService consultationService;

    @PostMapping
    public ResponseEntity<ConsultationResponseDTO> createConsultation(@Valid @RequestBody ConsultationRequestDTO requestDTO) {
        return new ResponseEntity<>(consultationService.createConsultation(requestDTO), HttpStatus.CREATED);
    }

    @GetMapping("/{id}")
    public ResponseEntity<ConsultationResponseDTO> getConsultationById(@PathVariable Long id) {
        return ResponseEntity.ok(consultationService.getConsultationById(id));
    }

    @GetMapping("/doctor/{doctorId}")
    public ResponseEntity<List<ConsultationResponseDTO>> getConsultationsByDoctorId(@PathVariable Long doctorId) {
        return ResponseEntity.ok(consultationService.getConsultationsByDoctorId(doctorId));
    }

    @GetMapping("/patient/{patientId}")
    public ResponseEntity<List<ConsultationResponseDTO>> getConsultationsByPatientId(@PathVariable Long patientId) {
        return ResponseEntity.ok(consultationService.getConsultationsByPatientId(patientId));
    }

    @PutMapping("/{id}/status")
    public ResponseEntity<ConsultationResponseDTO> updateConsultationStatus(
            @PathVariable Long id, @RequestParam ConsultationStatus status) {
        return ResponseEntity.ok(consultationService.updateConsultationStatus(id, status));
    }

    @PostMapping("/{id}/prescriptions")
    public ResponseEntity<ConsultationResponseDTO> addPrescription(
            @PathVariable Long id, @Valid @RequestBody PrescriptionDTO prescriptionDTO) {
        return ResponseEntity.ok(consultationService.addPrescription(id, prescriptionDTO));
    }
}
