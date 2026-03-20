package com.medflow.medflow.entity;

import jakarta.persistence.*;
import lombok.*;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "hospital_profiles")
public class HospitalProfile {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false, unique = true)
    private User user;

    private String name;
    private String registrationNumber;
    private String address;
    private String phone;
    private String email;

    private String isverifiedByAdmin;

    @Enumerated(EnumType.STRING)
    private HospitalType type;

    private Integer capacity;

    public enum HospitalType {
        PUBLIC, PRIVATE, CLINIC
    }
}
