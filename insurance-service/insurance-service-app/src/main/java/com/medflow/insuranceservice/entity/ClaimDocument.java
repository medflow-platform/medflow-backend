package com.medflow.insuranceservice.entity;

import com.medflow.insuranceservice.entity.enums.DocumentType;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDate;

@Entity
@Table(name = "claim_documents")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ClaimDocument {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // ── lien vers claim ─────────────────────────────────────────
    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "claim_id", nullable = false, unique = true)
    private Claim claim;

    // ── type de document / formulaire ──────────────────────────
    @Enumerated(EnumType.STRING)
    private DocumentType documentType;

    // ── infos bulletin / formulaire ────────────────────────────
    private String formNumber;              // numéro du bulletin
    private String contractNumber;
    private String matriculeAdherent;
    private String matriculeCnam;

    private String patientFullName;
    private String patientAddress;
    private String patientPostalCode;

    private String doctorFullName;
    private String doctorReference;
    private String establishmentName;
    private String establishmentAddress;

    private LocalDate careDate;
    private LocalDate admissionDate;
    private LocalDate dischargeDate;

    private String careCategory;            // texte libre si nécessaire
    private String medicalActLabel;
    private String medicalActCode;

    @Column(columnDefinition = "TEXT")
    private String doctorNotes;

    @Column(columnDefinition = "TEXT")
    private String observations;

    // ── fichier optionnel ──────────────────────────────────────
    private String fileName;
    private String fileUrl;
    private String fileType;
    private Long fileSize;

    @Builder.Default
    private Boolean hasAttachment = false;
}