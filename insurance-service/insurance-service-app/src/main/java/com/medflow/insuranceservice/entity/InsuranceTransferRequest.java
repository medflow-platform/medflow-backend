package com.medflow.insuranceservice.entity;

import com.medflow.insuranceservice.entity.enums.TransferStatus;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "insurance_transfer_requests")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class InsuranceTransferRequest {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String patientId;

    @Column(nullable = false)
    private String patientName;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "from_company_id", nullable = false)
    private InsuranceCompany fromCompany;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "to_company_id", nullable = false)
    private InsuranceCompany toCompany;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    @Builder.Default
    private TransferStatus status = TransferStatus.PENDING;

    @Builder.Default
    private Boolean approvedByOldCompany = false;

    @Builder.Default
    private Boolean approvedByNewCompany = false;

    @Column(columnDefinition = "TEXT")
    private String patientReason;

    @Column(columnDefinition = "TEXT")
    private String oldCompanyComment;

    @Column(columnDefinition = "TEXT")
    private String newCompanyComment;

    private LocalDate requestedEffectiveDate;
    private LocalDate effectiveTransferDate;

    @CreationTimestamp
    private LocalDateTime createdAt;

    @UpdateTimestamp
    private LocalDateTime updatedAt;
}