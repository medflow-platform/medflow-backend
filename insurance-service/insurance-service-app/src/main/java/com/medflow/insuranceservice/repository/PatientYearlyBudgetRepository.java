package com.medflow.insuranceservice.repository;

import com.medflow.insuranceservice.entity.PatientYearlyBudget;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface PatientYearlyBudgetRepository extends JpaRepository<PatientYearlyBudget, Long> {

    Optional<PatientYearlyBudget> findByPatientIdAndInsuranceCompany_CodeAndYear(
            String patientId,
            String insuranceCompanyCode,
            Integer year
    );

    List<PatientYearlyBudget> findByInsuranceCompany_Code(String insuranceCompanyCode);

    List<PatientYearlyBudget> findByPatientId(String patientId);
}