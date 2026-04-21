package com.medflow.insuranceservice.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.UpdateTimestamp;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(
    name = "patient_yearly_budgets",
    uniqueConstraints = {
        @UniqueConstraint(columnNames = {"patientId", "insurance_company_id", "year"})
    }
)
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PatientYearlyBudget {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // on garde String pour rester cohérent avec ton Claim actuel
    @Column(nullable = false)
    private String patientId;

    @Column
    private String patientName;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "insurance_company_id", nullable = false)
    private InsuranceCompany insuranceCompany;

    @Column(nullable = false)
    private Integer year;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal totalBudget;

    @Column(nullable = false, precision = 12, scale = 2)
    @Builder.Default
    private BigDecimal usedBudget = BigDecimal.ZERO;

    @Column(nullable = false, precision = 12, scale = 2)
    @Builder.Default
    private BigDecimal reservedBudget = BigDecimal.ZERO;

    @OneToMany(mappedBy = "patientYearlyBudget", cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    private java.util.List<PatientCareTypeBudget> careTypeBudgets = new java.util.ArrayList<>();

    @UpdateTimestamp
    private LocalDateTime updatedAt;
}