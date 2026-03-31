package com.medflow.stockservice.entity;

import com.medflow.stockservice.entity.enums.PriorityLevel;
import com.medflow.stockservice.entity.enums.RequestStatus;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;
import java.util.List;

@Entity
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class StockRequest {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private LocalDateTime requestDate;

    @Enumerated(EnumType.STRING)
    private RequestStatus requestStatus;

    @Enumerated(EnumType.STRING)
    private PriorityLevel requestPriority;

    private Long pharmacistId;

    // 🔥 NOUVEAU
    private String requestComment;

    // 🔗 relation avec RequestItem
    @OneToMany(mappedBy = "request", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<RequestItem> items;

    // 🔗 relation avec Delivery
    @OneToOne(mappedBy = "request", cascade = CascadeType.ALL)
    private Delivery delivery;
}
