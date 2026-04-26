package com.medflow.hospitalservice.controller;

import com.medflow.hospitalservice.dto.NotificationResponse;
import com.medflow.hospitalservice.service.NotificationService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/notifications")
@RequiredArgsConstructor
public class NotificationController {

    private final NotificationService notificationService;

    @GetMapping
    public List<NotificationResponse> getNotifications(Authentication authentication) {
        return notificationService.getNotifications(authentication);
    }

    @GetMapping("/unread-count")
    public Map<String, Long> getUnreadCount(Authentication authentication) {
        return Map.of("count", notificationService.getUnreadCount(authentication));
    }

    @PatchMapping("/{notificationId}/read")
    public NotificationResponse markAsRead(Authentication authentication, @PathVariable UUID notificationId) {
        return notificationService.markAsRead(authentication, notificationId);
    }

    @PatchMapping("/read-all")
    public Map<String, Integer> markAllAsRead(Authentication authentication) {
        return Map.of("updated", notificationService.markAllAsRead(authentication));
    }

    @org.springframework.web.bind.annotation.DeleteMapping
    public void clearAll(Authentication authentication) {
        notificationService.clearAll(authentication);
    }

    @GetMapping(value = "/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter stream(Authentication authentication,
            @RequestParam(name = "token", required = false) String token) {
        return notificationService.subscribe(authentication, token);
    }
}