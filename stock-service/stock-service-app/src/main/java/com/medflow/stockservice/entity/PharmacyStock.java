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

    private Long productId;

    private Integer quantity;
    private Integer minThreshold;

    private LocalDateTime lastUpdated;

    // 🔗 relation produit
    @OneToOne
    @JoinColumn(name = "product_id")
    private PharmacyProduct product;
}
