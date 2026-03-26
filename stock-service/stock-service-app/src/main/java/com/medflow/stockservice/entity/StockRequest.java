package com.medflow.stockservice.entity;

import com.medflow.stockservice.entity.enums.PriorityLevel;
import com.medflow.stockservice.entity.enums.RequestStatus;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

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
    private RequestStatus status;

    @Enumerated(EnumType.STRING)
    private PriorityLevel priority;

    private Long requestedBy; // pharmacist id
}
