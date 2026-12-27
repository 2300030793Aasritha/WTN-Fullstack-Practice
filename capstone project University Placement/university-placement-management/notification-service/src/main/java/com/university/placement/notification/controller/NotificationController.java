package com.university.placement.notification.controller;

import com.university.placement.notification.dto.NotificationDtos.*;
import com.university.placement.notification.entity.Notification;
import com.university.placement.notification.security.CustomUserPrincipal;
import com.university.placement.notification.service.NotificationService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/notifications")
public class NotificationController {

    private final NotificationService service;

    public NotificationController(NotificationService service) {
        this.service = service;
    }

    @GetMapping("/health")
    public Map<String, String> health() {
        return Map.of("service", "notification-service", "status", "UP", "port", "8087");
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('OFFICER', 'RECRUITER', 'INTERNAL')")
    public ResponseEntity<Notification> create(@Valid @RequestBody NotificationRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.create(req));
    }

    @PostMapping("/broadcast")
    @PreAuthorize("hasAnyRole('OFFICER', 'RECRUITER', 'INTERNAL')")
    public ResponseEntity<Map<String, Object>> broadcast(@Valid @RequestBody BroadcastRequest req) {
        return ResponseEntity.ok(service.broadcast(req));
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('OFFICER', 'INTERNAL')")
    public ResponseEntity<List<Notification>> getAll() {
        return ResponseEntity.ok(service.getAllForOfficer());
    }

    @GetMapping("/user/{userId}")
    public ResponseEntity<List<Notification>> getForUser(
            @PathVariable Long userId,
            @AuthenticationPrincipal CustomUserPrincipal principal) {
        return ResponseEntity.ok(service.getForUser(userId, principal));
    }

    @GetMapping("/user/{userId}/unread-count")
    public ResponseEntity<Map<String, Long>> unreadCount(
            @PathVariable Long userId,
            @AuthenticationPrincipal CustomUserPrincipal principal) {
        return ResponseEntity.ok(Map.of("unreadCount", service.unreadCount(userId, principal)));
    }

    @PatchMapping("/{id}/read")
    public ResponseEntity<Notification> markRead(
            @PathVariable Long id,
            @AuthenticationPrincipal CustomUserPrincipal principal) {
        return ResponseEntity.ok(service.markRead(id, principal));
    }

    @PatchMapping("/user/{userId}/read-all")
    public ResponseEntity<Map<String, Object>> markAllRead(
            @PathVariable Long userId,
            @AuthenticationPrincipal CustomUserPrincipal principal) {
        return ResponseEntity.ok(service.markAllRead(userId, principal));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Map<String, String>> delete(
            @PathVariable Long id,
            @AuthenticationPrincipal CustomUserPrincipal principal) {
        service.delete(id, principal);
        return ResponseEntity.ok(Map.of("message", "Notification deleted"));
    }
}
