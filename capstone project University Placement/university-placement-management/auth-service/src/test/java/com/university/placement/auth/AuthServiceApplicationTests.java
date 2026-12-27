package com.university.placement.auth;

import com.university.placement.auth.dto.AuthDtos.*;
import com.university.placement.auth.entity.Role;
import com.university.placement.auth.exception.Exceptions.ConflictException;
import com.university.placement.auth.exception.Exceptions.UnauthorizedException;
import com.university.placement.auth.security.JwtService;
import com.university.placement.auth.service.AuthService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
class AuthServiceApplicationTests {

    @Autowired
    private AuthService authService;

    @Autowired
    private JwtService jwtService;

    @Test
    void registerLoginAndPreventDuplicateEmail() {
        RegisterRequest req = new RegisterRequest();
        req.setFullName("Test Student");
        req.setEmail("student.test@university.edu");
        req.setPassword("Secret@123");
        req.setRole(Role.STUDENT);
        req.setPhone("9999988888");

        AuthResponse registered = authService.register(req);
        assertNotNull(registered.getToken());
        assertTrue(jwtService.isTokenValid(registered.getToken()));
        assertEquals(Role.STUDENT, registered.getRole());

        // Duplicate email must fail
        assertThrows(ConflictException.class, () -> authService.register(req));

        // Login succeeds with valid password
        LoginRequest login = new LoginRequest();
        login.setEmail("student.test@university.edu");
        login.setPassword("Secret@123");
        AuthResponse loggedIn = authService.login(login);
        assertNotNull(loggedIn.getToken());
        assertEquals(registered.getUserId(), loggedIn.getUserId());

        // Login fails with invalid password
        login.setPassword("WrongPass");
        assertThrows(UnauthorizedException.class, () -> authService.login(login));
    }
}
