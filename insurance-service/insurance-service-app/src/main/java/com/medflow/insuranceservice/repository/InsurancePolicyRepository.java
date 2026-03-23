package com.medflow.insuranceservice.repository;

import com.medflow.insuranceservice.entity.InsurancePolicy;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface InsurancePolicyRepository extends JpaRepository<InsurancePolicy, Long> {
    List<InsurancePolicy> findByPatientId(Long patientId);
    Optional<InsurancePolicy> findByPolicyNumber(String policyNumber);
}
