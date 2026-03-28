package com.medflow.appointmentservice.service;

import com.medflow.appointmentservice.dto.NotificationRequest;
import com.medflow.appointmentservice.dto.NotificationResponse;
import com.medflow.appointmentservice.entity.Notification;
import com.medflow.appointmentservice.repository.NotificationRepository;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;

@Service
public class NotificationService {

    private final NotificationRepository notificationRepository;

    public NotificationService(NotificationRepository notificationRepository) {
        this.notificationRepository = notificationRepository;
    }

    public NotificationResponse create(NotificationRequest request) {
        Notification notification = new Notification();
        notification.setRecipientId(request.getRecipientId());
        notification.setRecipientRole(request.getRecipientRole());
        notification.setEventType(request.getEventType());
        notification.setMessage(request.getMessage());
        notification.setAppointmentId(request.getAppointmentId());
        notification.setPatientId(request.getPatientId());
        notification.setDoctorId(request.getDoctorId());
        notification.setScheduledAt(request.getScheduledAt());
        notification.setPendingScheduledAt(request.getPendingScheduledAt());
        notification.setStatus(request.getStatus());
        notification.setPendingStatus(request.getPendingStatus());

        Notification saved = notificationRepository.save(notification);
        return toResponse(saved);
    }

    public List<NotificationResponse> getByRecipient(UUID userId) {
        return notificationRepository.findByRecipientIdOrderByCreatedAtDesc(userId)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    private NotificationResponse toResponse(Notification notification) {
        NotificationResponse response = new NotificationResponse();
        response.setId(notification.getId());
        response.setRecipientId(notification.getRecipientId());
        response.setRecipientRole(notification.getRecipientRole());
        response.setEventType(notification.getEventType());
        response.setMessage(notification.getMessage());
        response.setAppointmentId(notification.getAppointmentId());
        response.setPatientId(notification.getPatientId());
        response.setDoctorId(notification.getDoctorId());
        response.setScheduledAt(notification.getScheduledAt());
        response.setPendingScheduledAt(notification.getPendingScheduledAt());
        response.setStatus(notification.getStatus());
        response.setPendingStatus(notification.getPendingStatus());
        response.setCreatedAt(notification.getCreatedAt());
        return response;
    }
}
