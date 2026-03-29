package com.medflow.hospitalservice.entity;
import jakarta.persistence.*;
import lombok.*;
import java.util.UUID;
import com.medflow.hospitalservice.entity.enums.HospitalStatus;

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

    @Column(nullable = false, unique = true)
    private UUID userId;    

    private String name; 

    @Enumerated(EnumType.STRING)
    private HospitalStatus status;
}