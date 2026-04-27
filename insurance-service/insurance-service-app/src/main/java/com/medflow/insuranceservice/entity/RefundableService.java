package com.medflow.insuranceservice.entity;

import com.medflow.insuranceservice.entity.enums.CareType;
import com.medflow.insuranceservice.entity.enums.RefundStrategy;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;

@Entity
@Table(name = "refundable_services")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class RefundableService {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // compagnie concernée
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "insurance_company_id", nullable = false)
    private InsuranceCompany insuranceCompany;

    @Column(nullable = false)
    private String serviceCode; // CONSULT_GENERAL, BLOOD_ANALYSIS...

    @Column(nullable = false)
    private String serviceName; // Consultation générale

    @Enumerated(EnumType.STRING)
    private CareType careType;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private RefundStrategy refundStrategy;

    // selon la stratégie:
    // FIXED_AMOUNT -> valeur fixe en DT
    // PERCENTAGE   -> pourcentage (ex: 80)
    // CAPPED       -> on peut utiliser refundValue + maxRefundAmount
    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal refundValue;

    @Column(precision = 12, scale = 2)
    private BigDecimal maxRefundAmount;

    @Builder.Default
    private Boolean requiresDocument = false;

    @Builder.Default
    private Boolean requiresHospitalValidation = false;

    @Builder.Default
    private Boolean active = true;

    private String notes;
}