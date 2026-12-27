package com.university.placement.notification;

import com.university.placement.notification.dto.NotificationDtos.NotificationRequest;
import com.university.placement.notification.entity.Notification;
import com.university.placement.notification.exception.GlobalExceptionHandler.ForbiddenException;
import com.university.placement.notification.security.CustomUserPrincipal;
import com.university.placement.notification.service.NotificationService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
class NotificationServiceApplicationTests {

    @Autowired
    private NotificationService service;

    @Test
    void createListMarkReadAndEnforcePrivacy() {
        NotificationRequest req = new NotificationRequest();
        req.setUserId(50L);
        req.setTitle("Interview Alert");
        req.setMessage("Your interview is scheduled tomorrow.");
        req.setType("INTERVIEW");
        Notification n = service.create(req);
        assertFalse(n.isRead());

        CustomUserPrincipal owner = new CustomUserPrincipal(50L, "s50@uni.edu", "Owner", "STUDENT");
        CustomUserPrincipal other = new CustomUserPrincipal(51L, "s51@uni.edu", "Other", "STUDENT");

        assertEquals(1L, service.unreadCount(50L, owner));
        assertThrows(ForbiddenException.class, () -> service.getForUser(50L, other));

        Notification read = service.markRead(n.getId(), owner);
        assertTrue(read.isRead());
        assertEquals(0L, service.unreadCount(50L, owner));
    }
}
