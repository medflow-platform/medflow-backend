package com.medflow.insuranceservice.entity;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;

@Entity
@Table(name = "insurance_companies")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class InsuranceCompany {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String code;

    @Column(nullable = false)
    private String name;

    private String description;

    private String contactEmail;
    private String contactPhone;
    private String website;
    private String address;

    @Column(nullable = false)
    @Builder.Default
    private Boolean active = true;

    private Integer slaProcessingDays;

    private BigDecimal defaultYearlyBudget;

    @Column(unique = true)
    private String userId;
}