package com.medflow.insuranceservice.entity.enums;

public enum ClaimStatus {

    DRAFT,          // Doctor started the form but hasn't submitted yet
    PENDING,        // Submitted to insurance, waiting to be picked up
    FLAGGED,        // AI/System flagged for potential fraud/double-billing
    UNDER_REVIEW,   // Insurance agent is actively reviewing
    INFO_REQUIRED,  // Agent needs more documents from patient/doctor
    APPROVED,       // Insurance approved the claim
    REJECTED,       // Insurance rejected the claim
    APPEALED,       // Patient contested the rejection
    PAID,           // Patient has been reimbursed
    EXPIRED,        // Not processed within SLA time limit
    CLOSED          // Final state — no more actions possible
}