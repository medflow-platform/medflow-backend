package com.medflow.dmrservice.controller;

import com.medflow.dmrservice.dto.*;
import com.medflow.dmrservice.service.DmrService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/dmr")
@RequiredArgsConstructor
public class DmrController {

    private final DmrService dmrService;

    @PostMapping("/medicines")
    public ResponseEntity<Map<String, UUID>> createMedicine(@Valid @RequestBody CreateMedicineRequest request) {
        return new ResponseEntity<>(Map.of("id", dmrService.createMedicine(request)), HttpStatus.CREATED);
    }

    @GetMapping("/medicines")
    public ResponseEntity<List<MedicineResponse>> getMedicines() {
        return ResponseEntity.ok(dmrService.getMedicines());
    }

    @PostMapping("/medical-cases")
    public ResponseEntity<MedicalCaseResponse> createMedicalCase(@Valid @RequestBody CreateMedicalCaseRequest request) {
        return new ResponseEntity<>(dmrService.createMedicalCase(request), HttpStatus.CREATED);
    }

    @GetMapping("/patients/{patientId}/medical-cases")
    public ResponseEntity<List<MedicalCaseResponse>> getPatientMedicalCases(@PathVariable UUID patientId) {
        return ResponseEntity.ok(dmrService.getMedicalCasesByPatient(patientId));
    }

    @GetMapping("/doctors/{doctorId}/medical-cases")
    public ResponseEntity<List<MedicalCaseResponse>> getDoctorMedicalCases(@PathVariable UUID doctorId) {
        return ResponseEntity.ok(dmrService.getMedicalCasesByDoctor(doctorId));
    }

    @GetMapping("/medical-cases/{medicalCaseId}")
    public ResponseEntity<MedicalCaseDetailsResponse> getMedicalCaseDetails(@PathVariable UUID medicalCaseId) {
        return ResponseEntity.ok(dmrService.getMedicalCaseDetails(medicalCaseId));
    }

    @PostMapping("/medical-cases/{medicalCaseId}/consultations")
    public ResponseEntity<Map<String, UUID>> createConsultation(
            @PathVariable UUID medicalCaseId,
            @Valid @RequestBody CreateConsultationRequest request
    ) {
        return new ResponseEntity<>(Map.of("id", dmrService.createConsultation(medicalCaseId, request)), HttpStatus.CREATED);
    }

    @PostMapping("/medical-cases/{medicalCaseId}/imaging-requests")
    public ResponseEntity<Map<String, UUID>> createImagingRequest(
            @PathVariable UUID medicalCaseId,
            @Valid @RequestBody CreateImagingRequestRequest request
    ) {
        return new ResponseEntity<>(Map.of("id", dmrService.createImagingRequest(medicalCaseId, request)), HttpStatus.CREATED);
    }

    @PostMapping("/medical-cases/{medicalCaseId}/imaging-results")
    public ResponseEntity<Map<String, UUID>> createImagingResult(
            @PathVariable UUID medicalCaseId,
            @Valid @RequestBody CreateImagingResultRequest request
    ) {
        return new ResponseEntity<>(Map.of("id", dmrService.createImagingResult(medicalCaseId, request)), HttpStatus.CREATED);
    }

    @PostMapping("/medical-cases/{medicalCaseId}/prescriptions")
    public ResponseEntity<Map<String, UUID>> createPrescription(
            @PathVariable UUID medicalCaseId,
            @Valid @RequestBody CreatePrescriptionRequest request
    ) {
        return new ResponseEntity<>(Map.of("id", dmrService.createPrescription(medicalCaseId, request)), HttpStatus.CREATED);
    }

    @GetMapping("/prescriptions/{prescriptionId}/dosages")
    public ResponseEntity<List<DosageResponse>> getPrescriptionDosages(@PathVariable UUID prescriptionId) {
        return ResponseEntity.ok(dmrService.getPrescriptionDosages(prescriptionId));
    }

    @PatchMapping("/dosages/{dosageId}/taken")
    public ResponseEntity<DosageResponse> updateDosageTaken(
            @PathVariable UUID dosageId,
            @RequestBody UpdateDosageTakenRequest request
    ) {
        return ResponseEntity.ok(dmrService.updateDosageTaken(dosageId, request));
    }

    @GetMapping("/patients/{patientId}/prescriptions")
    public ResponseEntity<List<Map<String, Object>>> getPatientPrescriptions(@PathVariable UUID patientId) {
        return ResponseEntity.ok(dmrService.getPatientPrescriptions(patientId));
    }
}
