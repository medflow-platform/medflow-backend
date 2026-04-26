package com.medflow.hospitalservice.repository;

import com.medflow.hospitalservice.entity.Notification;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface NotificationRepository extends JpaRepository<Notification, UUID> {
    List<Notification> findByRecipientUserIdOrderByCreatedAtDesc(UUID recipientUserId);

    long countByRecipientUserIdAndReadFalse(UUID recipientUserId);

    Optional<Notification> findByIdAndRecipientUserId(UUID id, UUID recipientUserId);

    void deleteByRecipientUserId(UUID recipientUserId);

    List<Notification> findByRelatedEntityTypeAndRelatedEntityId(String relatedEntityType, String relatedEntityId);
}