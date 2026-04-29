package com.medflow.insuranceservice.repository;

import com.medflow.insuranceservice.entity.InsuranceCompany;
import com.medflow.insuranceservice.entity.RefundableService;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface RefundableServiceRepository extends JpaRepository<RefundableService, Long> {

    List<RefundableService> findByInsuranceCompany_Id(Long insuranceCompanyId);

    List<RefundableService> findByInsuranceCompany_Code(String code);

    List<RefundableService> findByInsuranceCompany_CodeAndActiveTrue(String code);

    Optional<RefundableService> findByInsuranceCompany_CodeAndServiceCode(String companyCode, String serviceCode);
    
}