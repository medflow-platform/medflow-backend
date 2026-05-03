package com.medflow.insuranceservice.entity;

import com.medflow.insuranceservice.entity.enums.CareType;
import com.medflow.insuranceservice.entity.enums.ClaimStatus;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "claims", indexes = {
    @Index(name = "idx_claim_patient_id", columnList = "patientId"),
    @Index(name = "idx_claim_doctor_id", columnList = "doctorId"),
    @Index(name = "idx_claim_status", columnList = "status"),
    @Index(name = "idx_claim_insurance_company", columnList = "insuranceCompany"),
    @Index(name = "idx_claim_created_at", columnList = "createdAt")
})
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Claim {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String patientId;

    @Column(nullable = false)
    private String doctorId;

    private Long consultationId;

    @Column(nullable = false)
    private String patientName;

    private String patientEmail;
    private String patientPhone;

    private String dependentName;
    private String dependentRelationship;

    @Column(nullable = false)
    private String insuranceCompany;

    @Column(columnDefinition = "TEXT")
    private String description;

    private BigDecimal amount;

    // Calculation fields
    private BigDecimal refundableAmount;
    private BigDecimal approvedAmount;
    private BigDecimal coveredAmount;
    private BigDecimal refundAmount;
    private BigDecimal ticketModerateur;

    @Builder.Default
    private Boolean isPaid = false;
    private String stripePaymentIntentId;

    @Column(columnDefinition = "TEXT")
    private String agentNotes;

    @Enumerated(EnumType.STRING)
    private CareType careType;

    private String serviceCode;
    private String serviceName;
    private LocalDate careDate;

    @ElementCollection
    @CollectionTable(name = "claim_attachments", joinColumns = @JoinColumn(name = "claim_id"))
    @Column(name = "attachment_url")
    @Builder.Default
    private List<String> attachmentUrls = new ArrayList<>();

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    @Builder.Default
    private ClaimStatus status = ClaimStatus.PENDING;

    @Column(columnDefinition = "TEXT")
    private String rejectionReason;

    private LocalDateTime paymentDate;

    private Double aiRiskScore;
    private String aiFraudReason;

    @Version
    private Long version;

    @CreationTimestamp
    private LocalDateTime createdAt;

    @UpdateTimestamp
    private LocalDateTime updatedAt;
}
