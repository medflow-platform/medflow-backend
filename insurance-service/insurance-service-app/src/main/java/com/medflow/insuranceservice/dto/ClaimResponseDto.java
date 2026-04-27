package com.medflow.insuranceservice.dto;

import com.medflow.insuranceservice.entity.enums.CareType;
import com.medflow.insuranceservice.entity.enums.ClaimStatus;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ClaimResponseDto {

    private Long id;

    private String patientId;
    private String doctorId;
    private String patientName;
    private String patientEmail;
    private String patientPhone;

    private String insuranceCompany;

    private BigDecimal amount;
    private BigDecimal refundableAmount;
    private BigDecimal approvedAmount;
    private BigDecimal coveredAmount;
    private BigDecimal refundAmount;
    private BigDecimal ticketModerateur;

    private boolean isPaid;
    private String stripePaymentIntentId;

    private String description;
    private String agentNotes;

    private CareType careType;
    private String serviceCode;
    private String serviceName;

    private ClaimStatus status;
    private String rejectionReason;

    private LocalDateTime paymentDate;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    
    private List<String> attachmentUrls;
}