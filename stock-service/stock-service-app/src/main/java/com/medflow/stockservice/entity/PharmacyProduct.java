package com.medflow.stockservice.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.medflow.stockservice.entity.enums.ItemCategory;
import jakarta.persistence.*;
import lombok.*;

@Entity
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PharmacyProduct {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String name;

    @Enumerated(EnumType.STRING)
    private ItemCategory category;

    private String dosage;
    private String form;
    private String manufacturer;

    // 🔗 relation avec stock
    @OneToOne(mappedBy = "product", cascade = CascadeType.ALL)
    @JsonIgnore
    private PharmacyStock stock;
}
