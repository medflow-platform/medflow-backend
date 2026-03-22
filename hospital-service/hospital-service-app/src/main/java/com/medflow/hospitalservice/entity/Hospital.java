package com.medflow.hospitalservice.entity;

import jakarta.persistence.*;
import lombok.*;

import java.util.UUID;

import com.medflow.hospitalservice.entity.enums.HospitalStatus;
import com.medflow.hospitalservice.entity.enums.HospitalType;

@Entity
@Table(name = "hospitals")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Hospital extends BaseEntity {

    @Id
    @GeneratedValue
    private UUID id;

    @Column(nullable = false)
    private String name;

    private String address;
    private String city;
    private String country;
    private String phone;
    private String email;

    @Enumerated(EnumType.STRING)
    private HospitalType type;

    @Enumerated(EnumType.STRING)
    private HospitalStatus status;
}
