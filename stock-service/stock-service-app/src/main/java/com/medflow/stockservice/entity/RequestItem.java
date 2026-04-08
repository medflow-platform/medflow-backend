package com.medflow.stockservice.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.*;

@Entity
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class RequestItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Integer requestedQuantity;


    private String itemNote;
    @ManyToOne
    @JoinColumn(name = "request_id")
    @JsonIgnore
    private StockRequest request;


    @ManyToOne
    @JoinColumn(name = "product_id")
    private PharmacyProduct product;
}
