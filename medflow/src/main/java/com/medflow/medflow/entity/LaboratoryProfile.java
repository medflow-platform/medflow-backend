package com.medflow.medflow.entity;

import jakarta.persistence.*;
import lombok.*;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "laboratory_profiles")
public class LaboratoryProfile {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false, unique = true)
    private User user;

    private String labName;
    private String registrationNumber;
    private String address;
    private String phone;
    private String email;
    private String accreditation;

    @Column(columnDefinition = "TEXT")
    private String openingHours;

    @Column(columnDefinition = "TEXT")
    private String servicesOffered;

    @Column(columnDefinition = "TEXT")
    private String supportedTests;

    private String isverifiedByAdmin;
}
