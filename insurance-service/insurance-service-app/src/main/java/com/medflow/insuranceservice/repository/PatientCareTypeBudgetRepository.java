package com.medflow.insuranceservice.repository;

import com.medflow.insuranceservice.entity.PatientCareTypeBudget;
import com.medflow.insuranceservice.entity.enums.CareType;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface PatientCareTypeBudgetRepository extends JpaRepository<PatientCareTypeBudget, Long> {
    List<PatientCareTypeBudget> findByPatientYearlyBudget_Id(Long budgetId);
    Optional<PatientCareTypeBudget> findByPatientYearlyBudget_IdAndCareType(Long budgetId, CareType careType);
}
