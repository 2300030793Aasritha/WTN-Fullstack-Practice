package com.university.placement.auth.service;

import com.university.placement.auth.dto.AuthDtos.*;
import com.university.placement.auth.entity.Role;
import com.university.placement.auth.entity.User;
import com.university.placement.auth.exception.Exceptions.*;
import com.university.placement.auth.repository.UserRepository;
import com.university.placement.auth.security.JwtService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestTemplate;

import java.math.BigDecimal;
import java.util.*;

@Service
public class AuthService {

    private static final Logger log = LoggerFactory.getLogger(AuthService.class);

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final RestTemplate restTemplate;
    private final String internalServiceKey;
    private final String studentServiceUrl;
    private final String companyServiceUrl;
    private final String notificationServiceUrl;

    public AuthService(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            JwtService jwtService,
            RestTemplate restTemplate,
            @Value("${service.internal.key}") String internalServiceKey,
            @Value("${services.student.url}") String studentServiceUrl,
            @Value("${services.company.url}") String companyServiceUrl,
            @Value("${services.notification.url}") String notificationServiceUrl) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.restTemplate = restTemplate;
        this.internalServiceKey = internalServiceKey;
        this.studentServiceUrl = studentServiceUrl;
        this.companyServiceUrl = companyServiceUrl;
        this.notificationServiceUrl = notificationServiceUrl;
    }

    @Transactional
    public AuthResponse register(RegisterRequest req) {
        String normalizedEmail = req.getEmail().trim().toLowerCase();
        if (userRepository.existsByEmailIgnoreCase(normalizedEmail)) {
            throw new ConflictException("An account with email " + normalizedEmail + " already exists.");
        }

        User user = new User();
        user.setFullName(req.getFullName().trim());
        user.setEmail(normalizedEmail);
        user.setPasswordHash(passwordEncoder.encode(req.getPassword()));
        user.setRole(req.getRole());
        user.setPhone(req.getPhone());
        user.setActive(true);
        user = userRepository.save(user);

        String token = jwtService.generateToken(user);
        AuthResponse response = buildBaseResponse(user, token);

        if (req.getRole() == Role.STUDENT) {
            tryCreateStudentProfile(user, req, response);
        } else if (req.getRole() == Role.RECRUITER) {
            tryCreateRecruiterProfile(user, req, response);
        }

        trySendWelcomeNotification(user);
        response.setMessage("Registration successful");
        return response;
    }

    public AuthResponse login(LoginRequest req) {
        String normalizedEmail = req.getEmail().trim().toLowerCase();
        User user = userRepository.findByEmailIgnoreCase(normalizedEmail)
                .orElseThrow(() -> new UnauthorizedException("Invalid email or password"));

        if (!user.isActive()) {
            throw new ForbiddenException("Your account has been deactivated. Contact the placement cell.");
        }

        if (!passwordEncoder.matches(req.getPassword(), user.getPasswordHash())) {
            throw new UnauthorizedException("Invalid email or password");
        }

        String token = jwtService.generateToken(user);
        AuthResponse response = buildBaseResponse(user, token);
        enrichProfileIds(user, response);
        response.setMessage("Login successful");
        return response;
    }

    public AuthResponse getCurrentUser(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with id: " + userId));
        AuthResponse response = buildBaseResponse(user, null);
        enrichProfileIds(user, response);
        return response;
    }

    public List<UserResponse> getAllUsers() {
        return userRepository.findAll().stream().map(this::toUserResponse).toList();
    }

    public UserResponse getUserById(Long id) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with id: " + id));
        return toUserResponse(user);
    }

    public List<UserResponse> getUsersByRole(Role role) {
        return userRepository.findByRole(role).stream().map(this::toUserResponse).toList();
    }

    @Transactional
    public UserResponse updateUserStatus(Long id, boolean active) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with id: " + id));
        user.setActive(active);
        return toUserResponse(userRepository.save(user));
    }

    @Transactional
    public void deleteUser(Long id) {
        if (!userRepository.existsById(id)) {
            throw new ResourceNotFoundException("User not found with id: " + id);
        }
        userRepository.deleteById(id);
    }

    private AuthResponse buildBaseResponse(User user, String token) {
        AuthResponse response = new AuthResponse();
        response.setToken(token);
        response.setUserId(user.getId());
        response.setFullName(user.getFullName());
        response.setEmail(user.getEmail());
        response.setRole(user.getRole());
        response.setPhone(user.getPhone());
        return response;
    }

    private UserResponse toUserResponse(User user) {
        return new UserResponse(user.getId(), user.getFullName(), user.getEmail(),
                user.getRole(), user.getPhone(), user.isActive(), user.getCreatedAt());
    }

    private HttpHeaders internalHeaders() {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.set("X-Service-Key", internalServiceKey);
        return headers;
    }

    @SuppressWarnings("unchecked")
    private void tryCreateStudentProfile(User user, RegisterRequest req, AuthResponse response) {
        try {
            Map<String, Object> body = new HashMap<>();
            body.put("userId", user.getId());
            body.put("fullName", user.getFullName());
            body.put("email", user.getEmail());
            body.put("phone", user.getPhone());
            body.put("rollNumber", hasText(req.getRollNumber()) ? req.getRollNumber().trim() : "STU" + System.currentTimeMillis() % 1000000);
            body.put("department", hasText(req.getDepartment()) ? req.getDepartment().trim() : "Engineering");
            body.put("branch", hasText(req.getBranch()) ? req.getBranch().trim().toUpperCase() : "CSE");
            body.put("cgpa", req.getCgpa() != null ? req.getCgpa() : BigDecimal.ZERO);
            body.put("activeBacklogs", req.getActiveBacklogs() != null ? req.getActiveBacklogs() : 0);
            body.put("totalBacklogs", req.getTotalBacklogs() != null ? req.getTotalBacklogs() : 0);
            body.put("graduationYear", req.getGraduationYear() != null ? req.getGraduationYear() : 2027);
            body.put("tenthPercentage", req.getTenthPercentage() != null ? req.getTenthPercentage() : BigDecimal.ZERO);
            body.put("twelfthPercentage", req.getTwelfthPercentage() != null ? req.getTwelfthPercentage() : BigDecimal.ZERO);
            body.put("skills", req.getSkills());
            body.put("resumeUrl", req.getResumeUrl());

            ResponseEntity<Map> res = restTemplate.exchange(
                    studentServiceUrl + "/api/students",
                    HttpMethod.POST,
                    new HttpEntity<>(body, internalHeaders()),
                    Map.class);
            if (res.getBody() != null && res.getBody().get("id") != null) {
                response.setStudentId(((Number) res.getBody().get("id")).longValue());
            }
        } catch (Exception ex) {
            log.warn("Could not auto-create student profile for user {}: {}", user.getId(), ex.getMessage());
        }
    }

    @SuppressWarnings("unchecked")
    private void tryCreateRecruiterProfile(User user, RegisterRequest req, AuthResponse response) {
        try {
            Long companyId = req.getCompanyId();
            String companyName = req.getCompanyName();

            if (companyId == null && hasText(req.getCompanyName())) {
                Map<String, Object> companyBody = new HashMap<>();
                companyBody.put("name", req.getCompanyName().trim());
                companyBody.put("industry", hasText(req.getCompanyIndustry()) ? req.getCompanyIndustry().trim() : "Technology");
                companyBody.put("contactEmail", hasText(req.getCompanyEmail()) ? req.getCompanyEmail().trim() : user.getEmail());
                companyBody.put("contactPhone", hasText(req.getCompanyPhone()) ? req.getCompanyPhone().trim() : user.getPhone());
                companyBody.put("website", req.getCompanyWebsite());
                companyBody.put("headquarters", hasText(req.getCompanyHeadquarters()) ? req.getCompanyHeadquarters().trim() : "India");

                ResponseEntity<Map> companyRes = restTemplate.exchange(
                        companyServiceUrl + "/api/companies",
                        HttpMethod.POST,
                        new HttpEntity<>(companyBody, internalHeaders()),
                        Map.class);
                if (companyRes.getBody() != null && companyRes.getBody().get("id") != null) {
                    companyId = ((Number) companyRes.getBody().get("id")).longValue();
                    companyName = String.valueOf(companyRes.getBody().get("name"));
                }
            }

            if (companyId != null) {
                Map<String, Object> recBody = new HashMap<>();
                recBody.put("userId", user.getId());
                recBody.put("companyId", companyId);
                recBody.put("fullName", user.getFullName());
                recBody.put("email", user.getEmail());
                recBody.put("phone", user.getPhone());
                recBody.put("designation", hasText(req.getDesignation()) ? req.getDesignation().trim() : "Campus Recruiter");

                ResponseEntity<Map> recRes = restTemplate.exchange(
                        companyServiceUrl + "/api/recruiters",
                        HttpMethod.POST,
                        new HttpEntity<>(recBody, internalHeaders()),
                        Map.class);
                if (recRes.getBody() != null && recRes.getBody().get("id") != null) {
                    response.setRecruiterId(((Number) recRes.getBody().get("id")).longValue());
                    response.setCompanyId(companyId);
                    response.setCompanyName(companyName != null ? companyName : String.valueOf(recRes.getBody().get("companyName")));
                }
            }
        } catch (Exception ex) {
            log.warn("Could not auto-create recruiter profile for user {}: {}", user.getId(), ex.getMessage());
        }
    }

    @SuppressWarnings("unchecked")
    private void enrichProfileIds(User user, AuthResponse response) {
        try {
            if (user.getRole() == Role.STUDENT) {
                ResponseEntity<Map> res = restTemplate.exchange(
                        studentServiceUrl + "/api/students/user/" + user.getId(),
                        HttpMethod.GET,
                        new HttpEntity<>(internalHeaders()),
                        Map.class);
                if (res.getBody() != null && res.getBody().get("id") != null) {
                    response.setStudentId(((Number) res.getBody().get("id")).longValue());
                }
            } else if (user.getRole() == Role.RECRUITER) {
                ResponseEntity<Map> res = restTemplate.exchange(
                        companyServiceUrl + "/api/recruiters/user/" + user.getId(),
                        HttpMethod.GET,
                        new HttpEntity<>(internalHeaders()),
                        Map.class);
                if (res.getBody() != null) {
                    if (res.getBody().get("id") != null) {
                        response.setRecruiterId(((Number) res.getBody().get("id")).longValue());
                    }
                    if (res.getBody().get("companyId") != null) {
                        response.setCompanyId(((Number) res.getBody().get("companyId")).longValue());
                    }
                    if (res.getBody().get("companyName") != null) {
                        response.setCompanyName(String.valueOf(res.getBody().get("companyName")));
                    }
                }
            }
        } catch (Exception ex) {
            log.debug("Optional profile enrichment skipped for user {}: {}", user.getId(), ex.getMessage());
        }
    }

    private void trySendWelcomeNotification(User user) {
        try {
            Map<String, Object> body = new HashMap<>();
            body.put("userId", user.getId());
            body.put("title", "Welcome to University Placement Portal");
            body.put("message", "Hello " + user.getFullName() + ", your " + user.getRole() + " account has been created successfully.");
            body.put("type", "GENERAL");
            restTemplate.exchange(
                    notificationServiceUrl + "/api/notifications",
                    HttpMethod.POST,
                    new HttpEntity<>(body, internalHeaders()),
                    Map.class);
        } catch (Exception ex) {
            log.debug("Welcome notification skipped: {}", ex.getMessage());
        }
    }

    private boolean hasText(String value) {
        return value != null && !value.trim().isEmpty();
    }
}
