package com.medflow.stockservice.entity;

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

    private Long requestId;
    private Long supplierId;

    private String status;

    private LocalDateTime deliveryDate;
    private String trackingNumber;

    // 🔗 relation request
    @OneToOne
    @JoinColumn(name = "request_id")
    private StockRequest request;

    // 🔗 delivery agent (user-service)
    private Long deliveryAgentId;
}
