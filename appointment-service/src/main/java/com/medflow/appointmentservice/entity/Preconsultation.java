package com.medflow.appointmentservice.entity;

import jakarta.persistence.*;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;
import java.util.List;

@Entity
@Getter
@Setter
public class Preconsultation {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long idP;

    @Lob
    @Column(columnDefinition = "TEXT")
    private String notes;

    @OneToMany(mappedBy = "preconsultation", cascade = CascadeType.ALL)
    @ToString.Exclude
    @EqualsAndHashCode.Exclude
    private List<PreconQuestion> questions;
}