package com.medflow.insuranceservice.entity;

import com.medflow.insuranceservice.entity.enums.CareType;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;

@Entity
@Table(
    name = "coverage_rules",
    uniqueConstraints = {
        @UniqueConstraint(columnNames = {"insurance_company_id", "care_type"})
    }
)
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CoverageRule {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "insurance_company_id", nullable = false)
    private InsuranceCompany insuranceCompany;

    @Enumerated(EnumType.STRING)
    @Column(name = "care_type", nullable = false)
    private CareType careType;

    /** Percentage of the claim amount covered (0 to 100) */
    @Column(nullable = false, precision = 5, scale = 2)
    private BigDecimal coveragePercentage;

    /** Optional hard cap — if set, covered amount cannot exceed this */
    @Column(precision = 12, scale = 2)
    private BigDecimal maxCoverageAmount;
}
