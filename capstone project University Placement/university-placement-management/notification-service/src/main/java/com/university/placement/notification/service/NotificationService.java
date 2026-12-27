package com.university.placement.notification.service;

import com.university.placement.notification.dto.NotificationDtos.*;
import com.university.placement.notification.entity.Notification;
import com.university.placement.notification.exception.GlobalExceptionHandler.*;
import com.university.placement.notification.repository.NotificationRepository;
import com.university.placement.notification.security.CustomUserPrincipal;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestTemplate;

import java.util.*;

@Service
public class NotificationService {

    private static final Logger log = LoggerFactory.getLogger(NotificationService.class);

    private final NotificationRepository repository;
    private final RestTemplate restTemplate;
    private final String internalServiceKey;
    private final String authServiceUrl;
    private final String studentServiceUrl;

    public NotificationService(
            NotificationRepository repository,
            RestTemplate restTemplate,
            @Value("${service.internal.key}") String internalServiceKey,
            @Value("${services.auth.url}") String authServiceUrl,
            @Value("${services.student.url}") String studentServiceUrl) {
        this.repository = repository;
        this.restTemplate = restTemplate;
        this.internalServiceKey = internalServiceKey;
        this.authServiceUrl = authServiceUrl;
        this.studentServiceUrl = studentServiceUrl;
    }

    @Transactional
    public Notification create(NotificationRequest req) {
        Notification n = new Notification();
        n.setUserId(req.getUserId());
        n.setTitle(req.getTitle().trim());
        n.setMessage(req.getMessage().trim());
        n.setType(req.getType() != null && !req.getType().isBlank() ? req.getType().toUpperCase() : "GENERAL");
        n.setReferenceId(req.getReferenceId());
        n.setRead(false);
        return repository.save(n);
    }

    @Transactional
    public Map<String, Object> broadcast(BroadcastRequest req) {
        Set<Long> targets = new LinkedHashSet<>();

        if (req.getUserIds() != null && !req.getUserIds().isEmpty()) {
            targets.addAll(req.getUserIds());
        } else if (req.getBranch() != null && !req.getBranch().isBlank()) {
            try {
                ResponseEntity<List<Map<String, Object>>> res = restTemplate.exchange(
                        studentServiceUrl + "/api/students?branch=" + req.getBranch().trim().toUpperCase(),
                        HttpMethod.GET,
                        new HttpEntity<>(internalHeaders()),
                        new ParameterizedTypeReference<>() {});
                if (res.getBody() != null) {
                    res.getBody().forEach(s -> {
                        if (s.get("userId") instanceof Number num) targets.add(num.longValue());
                    });
                }
            } catch (Exception ex) {
                log.warn("Branch lookup failed during broadcast: {}", ex.getMessage());
            }
        } else {
            String role = (req.getTargetRole() == null || req.getTargetRole().isBlank()) ? "STUDENT" : req.getTargetRole().toUpperCase();
            String path = "ALL".equals(role) ? "/api/auth/users" : "/api/auth/users/role/" + role;
            try {
                ResponseEntity<List<Map<String, Object>>> res = restTemplate.exchange(
                        authServiceUrl + path,
                        HttpMethod.GET,
                        new HttpEntity<>(internalHeaders()),
                        new ParameterizedTypeReference<>() {});
                if (res.getBody() != null) {
                    res.getBody().forEach(u -> {
                        if (u.get("id") instanceof Number num) targets.add(num.longValue());
                    });
                }
            } catch (Exception ex) {
                log.warn("User role lookup failed during broadcast: {}", ex.getMessage());
            }
        }

        List<Notification> saved = new ArrayList<>();
        for (Long userId : targets) {
            Notification n = new Notification();
            n.setUserId(userId);
            n.setTitle(req.getTitle().trim());
            n.setMessage(req.getMessage().trim());
            n.setType(req.getType() != null && !req.getType().isBlank() ? req.getType().toUpperCase() : "DRIVE");
            n.setReferenceId(req.getReferenceId());
            n.setRead(false);
            saved.add(n);
        }
        repository.saveAll(saved);
        return Map.of("sentCount", saved.size(), "message", "Broadcast sent to " + saved.size() + " user(s)");
    }

    public List<Notification> getForUser(Long userId, CustomUserPrincipal principal) {
        if (!principal.isOfficerOrInternal() && !Objects.equals(principal.getUserId(), userId)) {
            throw new ForbiddenException("You can only view your own notifications.");
        }
        return repository.findByUserIdOrderByCreatedAtDesc(userId);
    }

    public List<Notification> getAllForOfficer() {
        return repository.findAll().stream()
                .sorted(Comparator.comparing(Notification::getCreatedAt).reversed())
                .toList();
    }

    public long unreadCount(Long userId, CustomUserPrincipal principal) {
        if (!principal.isOfficerOrInternal() && !Objects.equals(principal.getUserId(), userId)) {
            throw new ForbiddenException("You can only view your own unread count.");
        }
        return repository.countByUserIdAndReadFalse(userId);
    }

    @Transactional
    public Notification markRead(Long id, CustomUserPrincipal principal) {
        Notification n = repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Notification not found: " + id));
        if (!principal.isOfficerOrInternal() && !Objects.equals(principal.getUserId(), n.getUserId())) {
            throw new ForbiddenException("You can only modify your own notifications.");
        }
        n.setRead(true);
        return repository.save(n);
    }

    @Transactional
    public Map<String, Object> markAllRead(Long userId, CustomUserPrincipal principal) {
        if (!principal.isOfficerOrInternal() && !Objects.equals(principal.getUserId(), userId)) {
            throw new ForbiddenException("You can only modify your own notifications.");
        }
        List<Notification> unread = repository.findByUserIdAndReadFalse(userId);
        unread.forEach(n -> n.setRead(true));
        repository.saveAll(unread);
        return Map.of("updatedCount", unread.size());
    }

    @Transactional
    public void delete(Long id, CustomUserPrincipal principal) {
        Notification n = repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Notification not found: " + id));
        if (!principal.isOfficerOrInternal() && !Objects.equals(principal.getUserId(), n.getUserId())) {
            throw new ForbiddenException("You can only delete your own notifications.");
        }
        repository.delete(n);
    }

    private HttpHeaders internalHeaders() {
        HttpHeaders headers = new HttpHeaders();
        headers.set("X-Service-Key", internalServiceKey);
        return headers;
    }
}
