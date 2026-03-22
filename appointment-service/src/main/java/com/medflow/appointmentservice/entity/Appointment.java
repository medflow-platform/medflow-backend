package com.medflow.appointmentservice.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import java.time.LocalDateTime;

@Entity
@Getter
@Setter
public class Appointment {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long idAp;

    private String type;
    private Long idPatient;
    private Long idDoctor;
    private Long idLabo;
    private String status;
    private LocalDateTime scheduledAt;
    private LocalDateTime createdAt = LocalDateTime.now();

    // Pending changes for patient confirmation
    private LocalDateTime pendingScheduledAt;
    private String pendingStatus;
    private boolean awaitingPatientConfirmation = false;

    // One appointment → one preconsultation
    @OneToOne(cascade = CascadeType.ALL)
    @JoinColumn(name = "preconsultation_id", referencedColumnName = "idP")
    private Preconsultation preconsultation;
}
