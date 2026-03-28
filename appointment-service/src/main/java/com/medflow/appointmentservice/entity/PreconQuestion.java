package com.medflow.appointmentservice.entity;

import jakarta.persistence.*;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.util.UUID;

@Entity
@Getter
@Setter
public class PreconQuestion {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String question;
    private String response;
    private UUID patientId;

    // Link to Preconsultation
    @ManyToOne
    @JoinColumn(name = "preconsultation_id")
    @ToString.Exclude             
    @EqualsAndHashCode.Exclude     
    private Preconsultation preconsultation;
}