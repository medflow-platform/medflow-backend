package com.medflow.insuranceservice.repository;

import com.medflow.insuranceservice.entity.PatientInsuranceRegistration;
import com.medflow.insuranceservice.entity.enums.RegistrationStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface PatientInsuranceRegistrationRepository extends JpaRepository<PatientInsuranceRegistration, Long> {
    List<PatientInsuranceRegistration> findByInsuranceCompany_Code(String companyCode);
    List<PatientInsuranceRegistration> findByInsuranceCompany_CodeAndStatus(String companyCode, RegistrationStatus status);
    List<PatientInsuranceRegistration> findByPatientId(String patientId);
    List<PatientInsuranceRegistration> findByStatus(RegistrationStatus status);
    boolean existsByPatientIdAndInsuranceCompany_CodeAndStatus(String patientId, String companyCode, RegistrationStatus status);
    List<PatientInsuranceRegistration> findByInsuranceCompany_UserIdAndStatus(String userId, RegistrationStatus status);
}
