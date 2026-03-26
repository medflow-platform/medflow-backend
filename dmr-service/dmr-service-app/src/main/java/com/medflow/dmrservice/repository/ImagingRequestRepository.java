package com.medflow.dmrservice.repository;

import com.medflow.dmrservice.entity.ImagingRequest;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface ImagingRequestRepository extends JpaRepository<ImagingRequest, UUID> {
    List<ImagingRequest> findByMedicalCaseId(UUID medicalCaseId);
    List<ImagingRequest> findByMedicalCaseIdOrderByCreatedAtAsc(UUID medicalCaseId);
    void deleteByMedicalCaseId(UUID medicalCaseId);
}
