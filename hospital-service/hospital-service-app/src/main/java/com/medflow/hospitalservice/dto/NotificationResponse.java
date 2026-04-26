package com.medflow.hospitalservice.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class NotificationResponse {
    private UUID id;
    private UUID notificationId;
    private UUID recipientUserId;
    private UUID hospitalId;
    private String category;
    private String severity;
    private String title;
    private String message;
    private String actorName;
    private String actorRole;
    private String relatedEntityType;
    private String relatedEntityId;
    private String link;
    private String priority;
    private String roomNumber;
    private String patientName;
    private String status;
    private boolean read;
    private LocalDateTime readAt;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}