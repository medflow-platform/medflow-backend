package com.medflow.medflow.entity;

import jakarta.persistence.*;
import lombok.*;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "doctor_profiles")
public class DoctorProfile {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false, unique = true)
    private User user;

    private String firstName;
    private String lastName;
    private String specialization;

    @Column(nullable = false)
    private String licenseNumber;
    private Integer yearsOfExperience;
    private Double consultationFee;

    @Column(columnDefinition = "TEXT")
    private String biography;

    @Builder.Default
    private Double ratingAverage = 0.0;

    @Builder.Default
    private Integer ratingCount = 0;
    private Long hospitalId;

    @Column(columnDefinition = "TEXT")
    private String availabilitySchedule;

    private String isverifiedByAdmin;
}
