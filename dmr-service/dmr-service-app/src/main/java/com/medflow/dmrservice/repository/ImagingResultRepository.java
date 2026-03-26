package com.medflow.dmrservice.repository;

import com.medflow.dmrservice.entity.ImagingResult;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface ImagingResultRepository extends JpaRepository<ImagingResult, UUID> {
    List<ImagingResult> findByMedicalCaseId(UUID medicalCaseId);
    List<ImagingResult> findByMedicalCaseIdOrderByResultDateAsc(UUID medicalCaseId);
    void deleteByMedicalCaseId(UUID medicalCaseId);
}
