package com.medflow.insuranceservice.scheduler;

import com.medflow.insuranceservice.entity.Claim;
import com.medflow.insuranceservice.entity.ClaimAuditLog;
import com.medflow.insuranceservice.entity.InsuranceCompany;
import com.medflow.insuranceservice.entity.enums.ClaimStatus;
import com.medflow.insuranceservice.repository.ClaimAuditLogRepository;
import com.medflow.insuranceservice.repository.ClaimRepository;
import com.medflow.insuranceservice.repository.InsuranceCompanyRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Component
@RequiredArgsConstructor
@Slf4j
public class SlaExpiryScheduler {

    private final ClaimRepository claimRepository;
    private final ClaimAuditLogRepository claimAuditLogRepository;
    private final InsuranceCompanyRepository insuranceCompanyRepository;

    /** Runs every day at midnight */
    @Scheduled(cron = "0 0 0 * * *")
    @Transactional
    public void expireOverdueClaims() {
        log.info("SLA Expiry Scheduler: checking for overdue PENDING claims...");

        List<Claim> pendingClaims = claimRepository.findByStatus(ClaimStatus.PENDING);
        int expiredCount = 0;

        for (Claim claim : pendingClaims) {
            if (claim.getCreatedAt() == null) continue;

            // Look up this company's SLA days; default to 30 if not set
            int slaDays = insuranceCompanyRepository
                    .findByCode(claim.getInsuranceCompany())
                    .map(InsuranceCompany::getSlaProcessingDays)
                    .filter(days -> days != null && days > 0)
                    .orElse(30);

            LocalDateTime deadline = claim.getCreatedAt().plusDays(slaDays);

            if (LocalDateTime.now().isAfter(deadline)) {
                claim.setStatus(ClaimStatus.EXPIRED);
                claimRepository.save(claim);

                claimAuditLogRepository.save(ClaimAuditLog.builder()
                        .claim(claim)
                        .oldStatus(ClaimStatus.PENDING)
                        .newStatus(ClaimStatus.EXPIRED)
                        .changedByUserId("SYSTEM")
                        .changedByUserName("SYSTEM")
                        .reason("Automatically expired: SLA of " + slaDays + " days exceeded")
                        .build());

                expiredCount++;
            }
        }

        log.info("SLA Expiry Scheduler: expired {} claims.", expiredCount);
    }
}
