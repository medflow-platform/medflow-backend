package com.medflow.insuranceservice.repository;

import com.medflow.insuranceservice.entity.InsuranceTransferRequest;
import com.medflow.insuranceservice.entity.enums.TransferStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface InsuranceTransferRequestRepository extends JpaRepository<InsuranceTransferRequest, Long> {

    List<InsuranceTransferRequest> findByPatientId(String patientId);

    List<InsuranceTransferRequest> findByStatus(TransferStatus status);

    List<InsuranceTransferRequest> findByFromCompany_Code(String code);

    List<InsuranceTransferRequest> findByToCompany_Code(String code);
}