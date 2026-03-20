package com.medflow.medflow.entity;

import jakarta.persistence.*;
import lombok.*;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "insurance_profiles")
public class InsuranceProfile {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false, unique = true)
    private User user;

    private String companyName;
    private String registrationNumber;
    private String address;
    private String phone;
    private String email;

    @Column(columnDefinition = "TEXT")
    private String coverageTypes;

    @Column(columnDefinition = "TEXT")
    private String claimProcessDescription;
}
