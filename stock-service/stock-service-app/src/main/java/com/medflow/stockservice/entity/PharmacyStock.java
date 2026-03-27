package com.medflow.stockservice.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PharmacyStock {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Integer availableQuantity;
    private Integer minThreshold;

    private LocalDateTime lastUpdated;

    // 🔥 NOUVEAU (important pharmacie)
    private LocalDateTime expirationDate;

    // 🔗 relation avec PharmacyProduct
    @OneToOne
    @JoinColumn(name = "product_id", unique = true)
    private PharmacyProduct product;
}
