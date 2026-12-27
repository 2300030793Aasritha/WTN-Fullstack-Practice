package com.university.placement.notification.security;

public class CustomUserPrincipal {
    private final Long userId;
    private final String email;
    private final String fullName;
    private final String role;

    public CustomUserPrincipal(Long userId, String email, String fullName, String role) {
        this.userId = userId;
        this.email = email;
        this.fullName = fullName;
        this.role = role;
    }

    public Long getUserId() { return userId; }
    public String getEmail() { return email; }
    public String getFullName() { return fullName; }
    public String getRole() { return role; }
    public boolean isOfficerOrInternal() { return "OFFICER".equals(role) || "INTERNAL".equals(role); }
}
