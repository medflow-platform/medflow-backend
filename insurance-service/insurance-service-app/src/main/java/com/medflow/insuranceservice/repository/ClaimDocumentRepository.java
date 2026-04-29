package com.medflow.insuranceservice.repository;

import com.medflow.insuranceservice.entity.ClaimDocument;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface ClaimDocumentRepository extends JpaRepository<ClaimDocument, Long> {

    Optional<ClaimDocument> findByClaim_Id(Long claimId);
}