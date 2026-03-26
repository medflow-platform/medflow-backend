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
    UUID updateConsultation(UUID consultationId, UpdateConsultationRequest request);
    void deleteConsultation(UUID consultationId, UUID doctorId);
    UUID createImagingRequest(UUID medicalCaseId, CreateImagingRequestRequest request);
    UUID updateImagingRequest(UUID imagingRequestId, UpdateImagingRequestRequest request);
    void deleteImagingRequest(UUID imagingRequestId, UUID doctorId);
    UUID createImagingResult(UUID medicalCaseId, CreateImagingResultRequest request);
    UUID createPrescription(UUID medicalCaseId, CreatePrescriptionRequest request);
    UUID updatePrescription(UUID prescriptionId, UpdatePrescriptionRequest request);
    void deletePrescription(UUID prescriptionId, UUID doctorId);
    List<DosageResponse> getPrescriptionDosages(UUID prescriptionId);
    DosageResponse updateDosage(UUID dosageId, UpdateDosageRequest request);
    void deleteDosage(UUID dosageId, UUID doctorId);
    DosageResponse updateDosageTaken(UUID dosageId, UpdateDosageTakenRequest request);
    List<Map<String, Object>> getPatientPrescriptions(UUID patientId);
}
