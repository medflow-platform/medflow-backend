package com.medflow.insuranceservice.entity.enums;



public enum RefundStrategy {
    FIXED_AMOUNT,   // Always refund a fixed amount — ex: always 60 DT
    PERCENTAGE,     // Refund a % of the invoice — ex: 80% of 100 DT = 80 DT
    CAPPED          // Refund 100% but with a ceiling — ex: max 120 DT
}