package com.medflow.insuranceservice.entity;

import com.medflow.insuranceservice.entity.enums.CareType;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;

@Entity
@Table(name = "patient_care_type_budgets")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@ToString(exclude = "patientYearlyBudget")
@EqualsAndHashCode(exclude = "patientYearlyBudget")
public class PatientCareTypeBudget {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "yearly_budget_id", nullable = false)
    private PatientYearlyBudget patientYearlyBudget;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private CareType careType;

    @Column(nullable = false, precision = 12, scale = 2)
    @Builder.Default
    private BigDecimal allocatedLimit = BigDecimal.ZERO;

    @Column(nullable = false, precision = 12, scale = 2)
    @Builder.Default
    private BigDecimal usedAmount = BigDecimal.ZERO;
}
