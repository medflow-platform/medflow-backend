package com.medflow.dmrservice.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Table(name = "imaging_result")
public class ImagingResult {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "medical_case_id", nullable = false)
    private MedicalCase medicalCase;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "imaging_request_id", nullable = false)
    private ImagingRequest imagingRequest;

    @Column(nullable = false)
    private UUID doctorId;

    @Column(columnDefinition = "TEXT", nullable = false)
    private String resultText;

    @Column(nullable = false)
    private LocalDateTime resultDate;

    @CreationTimestamp
    @Column(updatable = false)
    private LocalDateTime createdAt;
}
