package com.medflow.userservice.entity;

import jakarta.persistence.*;
import lombok.*;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "insurance_profiles")
public class InsuranceProfile {

    @Id
    private UUID userId;

    @OneToOne(fetch = FetchType.LAZY)
    @MapsId
    @JoinColumn(name = "user_id")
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
