package com.medflow.insuranceservice.repository;

import com.medflow.insuranceservice.entity.ClaimAuditLog;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ClaimAuditLogRepository extends JpaRepository<ClaimAuditLog, Long> {

    List<ClaimAuditLog> findByClaim_IdOrderByCreatedAtDesc(Long claimId);
}