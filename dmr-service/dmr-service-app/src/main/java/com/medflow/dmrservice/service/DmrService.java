package com.medflow.dmrservice.service;

import com.medflow.dmrservice.dto.*;

import java.util.List;
import java.util.Map;
import java.util.UUID;

public interface DmrService {
    UUID createMedicine(CreateMedicineRequest request);
    List<MedicineResponse> getMedicines();
    MedicalCaseResponse createMedicalCase(CreateMedicalCaseRequest request);
    List<MedicalCaseResponse> getMedicalCasesByPatient(UUID patientId);
    List<MedicalCaseResponse> getMedicalCasesByDoctor(UUID doctorId);
    MedicalCaseDetailsResponse getMedicalCaseDetails(UUID medicalCaseId);
    UUID createConsultation(UUID medicalCaseId, CreateConsultationRequest request);
    UUID createImagingRequest(UUID medicalCaseId, CreateImagingRequestRequest request);
    UUID createImagingResult(UUID medicalCaseId, CreateImagingResultRequest request);
    UUID createPrescription(UUID medicalCaseId, CreatePrescriptionRequest request);
    List<DosageResponse> getPrescriptionDosages(UUID prescriptionId);
    DosageResponse updateDosageTaken(UUID dosageId, UpdateDosageTakenRequest request);
    List<Map<String, Object>> getPatientPrescriptions(UUID patientId);
}
