package com.medflow.insuranceservice.mapper;

import com.medflow.insuranceservice.dto.ClaimResponseDto;
import com.medflow.insuranceservice.dto.CreateClaimRequestDto;
import com.medflow.insuranceservice.entity.Claim;
import com.medflow.insuranceservice.entity.enums.ClaimStatus;
import org.springframework.stereotype.Component;

@Component
public class ClaimMapper {

    public Claim toEntity(CreateClaimRequestDto dto) {
        if (dto == null) {
            return null;
        }

        return Claim.builder()
                .patientId(dto.getPatientId())
                .doctorId(dto.getDoctorId())
                .patientName(dto.getPatientName())
                .patientEmail(dto.getPatientEmail())
                .patientPhone(dto.getPatientPhone())
                .insuranceCompany(dto.getInsuranceCompany())
                .amount(dto.getAmount())
                .description(dto.getDescription())
                .careType(dto.getCareType())
                .serviceCode(dto.getServiceCode())
                .serviceName(dto.getServiceName())
                .status(ClaimStatus.PENDING)
                .build();
    }

    public ClaimResponseDto toResponseDto(Claim claim) {
        if (claim == null) {
            return null;
        }

        return ClaimResponseDto.builder()
                .id(claim.getId())
                .patientId(claim.getPatientId())
                .doctorId(claim.getDoctorId())
                .patientName(claim.getPatientName())
                .patientEmail(claim.getPatientEmail())
                .patientPhone(claim.getPatientPhone())
                .insuranceCompany(claim.getInsuranceCompany())
                .amount(claim.getAmount())
                .refundableAmount(claim.getRefundableAmount())
                .approvedAmount(claim.getApprovedAmount())
                .coveredAmount(claim.getCoveredAmount())
                .refundAmount(claim.getRefundAmount())
                .ticketModerateur(claim.getTicketModerateur())
                .isPaid(claim.getIsPaid() != null ? claim.getIsPaid() : false)
                .stripePaymentIntentId(claim.getStripePaymentIntentId())
                .description(claim.getDescription())
                .agentNotes(claim.getAgentNotes())
                .careType(claim.getCareType())
                .serviceCode(claim.getServiceCode())
                .serviceName(claim.getServiceName())
                .status(claim.getStatus())
                .rejectionReason(claim.getRejectionReason())
                .paymentDate(claim.getPaymentDate())
                .createdAt(claim.getCreatedAt())
                .updatedAt(claim.getUpdatedAt())
                .attachmentUrls(claim.getAttachmentUrls())
                .build();
    }
}