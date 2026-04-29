package com.medflow.insuranceservice.entity.enums;



public enum TransferStatus {
    PENDING,                  // Patient submitted the transfer request
    OLD_COMPANY_ACCEPTED,     // Ex: STAR accepted to release the patient
    NEW_COMPANY_ACCEPTED,     // Ex: CNAM accepted to onboard the patient
    COMPLETED,                // Both companies accepted → transfer is done
    REJECTED_BY_OLD_COMPANY,  // Old company refused to release
    REJECTED_BY_NEW_COMPANY,  // New company refused to onboard
    CANCELLED                 // Patient cancelled the request
}