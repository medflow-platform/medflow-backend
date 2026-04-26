package com.medflow.hospitalservice.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.UUID;

@Entity
@Table(name = "notifications")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Notification extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(unique = true, nullable = false, updatable = false)
    private UUID notificationId;

    @Column(nullable = false)
    private UUID recipientUserId;

    @Column(nullable = false)
    private UUID hospitalId;

    @Column(nullable = false)
    private String category;

    @Column(nullable = false)
    private String severity;

    @Column(nullable = false)
    private String title;

    @Column(length = 2000, nullable = false)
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

    @Column(name = "is_read", nullable = false)
    private boolean read;

    private java.time.LocalDateTime readAt;

    @PrePersist
    public void ensureNotificationId() {
        if (notificationId == null) {
            notificationId = UUID.randomUUID();
        }
    }

    @PreUpdate
    public void markReadTimestamp() {
        if (read && readAt == null) {
            readAt = java.time.LocalDateTime.now();
        }
    }
}