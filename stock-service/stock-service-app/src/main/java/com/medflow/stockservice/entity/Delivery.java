package com.medflow.stockservice.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.medflow.stockservice.entity.enums.DeliveryStatus;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Delivery {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // 🔥 بدل String → enum
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private DeliveryStatus deliveryStatus;

    private LocalDateTime deliveryDate;
    private String trackingNumber;

    // 🔗 relation avec StockRequest
    @OneToOne
    @JoinColumn(name = "request_id")
    @JsonIgnore
    private StockRequest request;

    // 🔗 microservice user
    private Long deliveryAgentId;
    private Long supplierId;
}
