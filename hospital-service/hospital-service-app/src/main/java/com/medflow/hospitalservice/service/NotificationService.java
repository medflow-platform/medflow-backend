package com.medflow.hospitalservice.service;

import com.medflow.hospitalservice.dto.NotificationCreateRequest;
import com.medflow.hospitalservice.dto.NotificationResponse;
import com.medflow.hospitalservice.entity.Notification;
import com.medflow.hospitalservice.entity.Room;
import com.medflow.hospitalservice.entity.Staff;
import com.medflow.hospitalservice.entity.Task;
import com.medflow.hospitalservice.repository.NotificationRepository;
import com.medflow.hospitalservice.repository.StaffRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

@Slf4j
@Service
@RequiredArgsConstructor
public class NotificationService {

    private static final long SSE_TIMEOUT_MS = 0L;

    private final NotificationRepository notificationRepository;
    private final StaffRepository staffRepository;
    private final com.medflow.hospitalservice.repository.RoomRepository roomRepository;
    private final com.medflow.hospitalservice.security.JwtUtil jwtUtil;

    private final Map<UUID, CopyOnWriteArrayList<SseEmitter>> emittersByUser = new ConcurrentHashMap<>();

    public SseEmitter subscribe(Authentication authentication, String token) {
        UUID userId = resolveUserId(authentication, token);
        if (userId == null) {
            throw new SecurityException("Unable to resolve user identity for notification stream.");
        }

        SseEmitter emitter = new SseEmitter(SSE_TIMEOUT_MS);
        registerEmitter(userId, emitter);

        try {
            emitter.send(SseEmitter.event()
                    .name("connected")
                    .data(Map.of("connected", true, "userId", userId.toString()), MediaType.APPLICATION_JSON));
        } catch (IOException ex) {
            emitter.completeWithError(ex);
        }

        return emitter;
    }

    @Transactional
    public NotificationResponse create(NotificationCreateRequest request) {
        Notification notification = Notification.builder()
                .recipientUserId(request.getRecipientUserId())
                .hospitalId(request.getHospitalId())
                .category(defaultText(request.getCategory(), "GENERAL"))
                .severity(defaultText(request.getSeverity(), "INFO"))
                .title(defaultText(request.getTitle(), "Hospital Update"))
                .message(defaultText(request.getMessage(), "You have a new hospital notification."))
                .actorName(defaultText(request.getActorName(), "Hospital System"))
                .actorRole(defaultText(request.getActorRole(), "SYSTEM"))
                .relatedEntityType(request.getRelatedEntityType())
                .relatedEntityId(request.getRelatedEntityId())
                .link(request.getLink())
                .read(false)
                .priority(request.getPriority())
                .roomNumber(request.getRoomNumber())
                .patientName(request.getPatientName())
                .build();

        Notification saved = notificationRepository.save(notification);
        NotificationResponse response = toResponse(saved);
        broadcastToUser(saved.getRecipientUserId(), response);
        return response;
    }

    public List<NotificationResponse> getNotifications(Authentication authentication) {
        UUID userId = resolveUserId(authentication, null);
        if (userId == null) {
            throw new SecurityException("Unable to resolve user identity.");
        }

        return notificationRepository.findByRecipientUserIdOrderByCreatedAtDesc(userId)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    public long getUnreadCount(Authentication authentication) {
        UUID userId = resolveUserId(authentication, null);
        if (userId == null) {
            throw new SecurityException("Unable to resolve user identity.");
        }
        return notificationRepository.countByRecipientUserIdAndReadFalse(userId);
    }

    @Transactional
    public NotificationResponse markAsRead(Authentication authentication, UUID notificationId) {
        UUID userId = resolveUserId(authentication, null);
        if (userId == null) {
            throw new SecurityException("Unable to resolve user identity.");
        }

        Notification notification = notificationRepository.findByIdAndRecipientUserId(notificationId, userId)
                .orElseThrow(() -> new IllegalArgumentException("Notification not found"));
        notification.setRead(true);
        if (notification.getReadAt() == null) {
            notification.setReadAt(LocalDateTime.now());
        }

        return toResponse(notificationRepository.save(notification));
    }

    @Transactional
    public int markAllAsRead(Authentication authentication) {
        UUID userId = resolveUserId(authentication, null);
        if (userId == null) {
            throw new SecurityException("Unable to resolve user identity.");
        }

        List<Notification> notifications = notificationRepository.findByRecipientUserIdOrderByCreatedAtDesc(userId);
        int updated = 0;
        for (Notification notification : notifications) {
            if (!notification.isRead()) {
                notification.setRead(true);
                if (notification.getReadAt() == null) {
                    notification.setReadAt(LocalDateTime.now());
                }
                updated++;
            }
        }

        if (updated > 0) {
            notificationRepository.saveAll(notifications);
        }

        return updated;
    }

    @Transactional
    public void clearAll(Authentication authentication) {
        UUID userId = resolveUserId(authentication, null);
        if (userId == null) {
            throw new SecurityException("Unable to resolve user identity.");
        }
        notificationRepository.deleteByRecipientUserId(userId);
    }

    public void notifyTaskCreated(Task task) {
        Staff staff = task.getAssignedStaff();
        if (staff == null || staff.getUserId() == null) {
            return;
        }

        String title = defaultText(task.getTitle(), "New task assigned");
        
        String roomNumber = null;
        if (task.getRoomId() != null) {
            roomNumber = roomRepository.findById(task.getRoomId())
                    .map(r -> r.getRoomNumber() != null ? r.getRoomNumber() : r.getId().toString().substring(0, 8))
                    .orElse(null);
        }

        // Build human-readable descriptive message
        StringBuilder messageBuilder = new StringBuilder();
        boolean isUrgent = task.getOrigin() != null && task.getOrigin().name().equalsIgnoreCase("SYSTEM");
        
        if (isUrgent) {
            messageBuilder.append("Urgent task assigned: ");
        } else {
            messageBuilder.append("Assigned to you: ");
        }
        
        messageBuilder.append(title);
        
        if (roomNumber != null) {
            messageBuilder.append(" in Room ").append(roomNumber);
        }
        
        if (task.getPatientId() != null) {
            // Patient details are usually contextually clear or provided by the frontend enrichment
            // but we can add a placeholder or fetch if necessary. 
            // For now, let's keep it clean as requested.
        }

        create(NotificationCreateRequest.builder()
                .recipientUserId(staff.getUserId())
                .hospitalId(staff.getHospital() != null ? staff.getHospital().getId() : null)
                .category("TASK")
                .severity(isUrgent ? "URGENT" : "INFO")
                .title("New clinical task")
                .message(messageBuilder.toString())
                .actorName("Hospital System")
                .actorRole("SYSTEM")
                .relatedEntityType("TASK")
                .relatedEntityId(task.getId() != null ? task.getId().toString() : null)
                .priority(task.getPriority() != null ? task.getPriority().name() : "MEDIUM")
                .roomNumber(roomNumber)
                .link("/nurse/tasks?taskId=" + (task.getId() != null ? task.getId().toString() : ""))
                .build());
    }

    public void notifyRoomAssignment(Staff staff, Room room) {
        if (staff == null || staff.getUserId() == null || room == null) {
            return;
        }

        String roomLabel = room.getRoomNumber() != null ? room.getRoomNumber() : room.getId().toString();
        create(NotificationCreateRequest.builder()
                .recipientUserId(staff.getUserId())
                .hospitalId(staff.getHospital() != null ? staff.getHospital().getId() : null)
                .category("ASSIGNMENT")
                .severity("INFO")
                .title("New room assignment")
                .message("You were assigned to room " + roomLabel + ". Check your tasks for the initial assessment.")
                .actorName("Hospital System")
                .actorRole("SYSTEM")
                .relatedEntityType("ROOM")
                .relatedEntityId(room.getId() != null ? room.getId().toString() : null)
                .link("/hospital/rooms")
                .build());
    }

    public void notifyUnassignedRoomAlert(Staff staff, Room room) {
        if (staff == null || staff.getUserId() == null || room == null) {
            return;
        }

        String department = room.getDepartment() != null && room.getDepartment().getName() != null
                ? room.getDepartment().getName()
                : "N/A";
        create(NotificationCreateRequest.builder()
                .recipientUserId(staff.getUserId())
                .hospitalId(staff.getHospital() != null ? staff.getHospital().getId() : null)
                .category("ALERT")
                .severity("URGENT")
                .title("Unassigned room needs attention")
                .message("Room " + (room.getRoomNumber() != null ? room.getRoomNumber() : room.getId())
                        + " in " + department + " needs staff assignment.")
                .actorName("Hospital System")
                .actorRole("SYSTEM")
                .relatedEntityType("ROOM")
                .relatedEntityId(room.getId() != null ? room.getId().toString() : null)
                .link("/hospital/rooms")
                .build());
    }

    @Transactional
    public void notifyTaskUpdated(Task task) {
        if (task.getId() == null) return;
        
        List<Notification> related = notificationRepository.findByRelatedEntityTypeAndRelatedEntityId(
                "TASK", task.getId().toString());
        
        if (related.isEmpty()) return;

        String newStatus = task.getStatus() != null ? task.getStatus().name() : "PENDING";
        
        for (Notification notification : related) {
            // Update status and potentially the message
            notification.setStatus(newStatus);
            
            if ("DONE".equalsIgnoreCase(newStatus)) {
                notification.setRead(true); // Auto-read on completion
                notification.setSeverity("SUCCESS");
                if (notification.getReadAt() == null) {
                    notification.setReadAt(LocalDateTime.now());
                }
            } else if ("IN_PROGRESS".equalsIgnoreCase(newStatus)) {
                notification.setSeverity("INFO");
            }
            
            notificationRepository.save(notification);
            broadcastToUser(notification.getRecipientUserId(), toResponse(notification));
        }
    }

    @Transactional
    public void notifyTaskDeleted(UUID taskId) {
        if (taskId == null) return;
        
        List<Notification> related = notificationRepository.findByRelatedEntityTypeAndRelatedEntityId(
                "TASK", taskId.toString());
        
        for (Notification notification : related) {
            notification.setStatus("CANCELLED");
            notification.setSeverity("INFO");
            notification.setRead(true);
            notificationRepository.save(notification);
            broadcastToUser(notification.getRecipientUserId(), toResponse(notification));
        }
    }

    private NotificationResponse toResponse(Notification notification) {
        return NotificationResponse.builder()
                .id(notification.getId())
                .notificationId(notification.getNotificationId())
                .recipientUserId(notification.getRecipientUserId())
                .hospitalId(notification.getHospitalId())
                .category(notification.getCategory())
                .severity(notification.getSeverity())
                .title(notification.getTitle())
                .message(notification.getMessage())
                .actorName(notification.getActorName())
                .actorRole(notification.getActorRole())
                .relatedEntityType(notification.getRelatedEntityType())
                .relatedEntityId(notification.getRelatedEntityId())
                .link(notification.getLink())
                .read(notification.isRead())
                .readAt(notification.getReadAt())
                .createdAt(notification.getCreatedAt())
                .updatedAt(notification.getUpdatedAt())
                .priority(notification.getPriority())
                .roomNumber(notification.getRoomNumber())
                .patientName(notification.getPatientName())
                .status(notification.getStatus())
                .build();
    }

    private void broadcastToUser(UUID userId, NotificationResponse response) {
        List<SseEmitter> emitters = emittersByUser.get(userId);
        if (emitters == null || emitters.isEmpty()) {
            return;
        }

        List<SseEmitter> deadEmitters = new ArrayList<>();
        for (SseEmitter emitter : emitters) {
            try {
                emitter.send(SseEmitter.event()
                        .name("notification")
                        .data(response, MediaType.APPLICATION_JSON));
            } catch (IOException ex) {
                deadEmitters.add(emitter);
                emitter.completeWithError(ex);
            }
        }

        if (!deadEmitters.isEmpty()) {
            emitters.removeAll(deadEmitters);
        }
    }

    private void registerEmitter(UUID userId, SseEmitter emitter) {
        emittersByUser.computeIfAbsent(userId, ignored -> new CopyOnWriteArrayList<>()).add(emitter);
        emitter.onCompletion(() -> removeEmitter(userId, emitter));
        emitter.onTimeout(() -> removeEmitter(userId, emitter));
        emitter.onError(ex -> removeEmitter(userId, emitter));
    }

    private void removeEmitter(UUID userId, SseEmitter emitter) {
        List<SseEmitter> emitters = emittersByUser.get(userId);
        if (emitters == null) {
            return;
        }

        emitters.remove(emitter);
        if (emitters.isEmpty()) {
            emittersByUser.remove(userId);
        }
    }

    private UUID resolveUserId(Authentication authentication, String token) {
        if (token != null && !token.isBlank()) {
            try {
                return UUID.fromString(jwtUtil.extractUserId(token));
            } catch (IllegalArgumentException ex) {
                return null;
            }
        }

        if (authentication != null && authentication.getPrincipal() != null) {
            Object principal = authentication.getPrincipal();
            try {
                return UUID.fromString(String.valueOf(principal));
            } catch (IllegalArgumentException ignored) {
                return null;
            }
        }

        return null;
    }

    private String defaultText(String value, String fallback) {
        return value == null || value.isBlank() ? fallback : value;
    }
}