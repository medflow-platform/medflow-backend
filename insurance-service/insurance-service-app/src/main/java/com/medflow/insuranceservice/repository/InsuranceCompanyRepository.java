package com.medflow.insuranceservice.repository;

import com.medflow.insuranceservice.entity.InsuranceCompany;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface InsuranceCompanyRepository extends JpaRepository<InsuranceCompany, Long> {

    Optional<InsuranceCompany> findByCode(String code);

    boolean existsByCode(String code);

    boolean existsByCodeAndIdNot(String code, Long id);
    Optional<InsuranceCompany> findByUserId(String userId);
}