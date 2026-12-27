package com.university.placement.auth.security;

import io.jsonwebtoken.Claims;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;

@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private final JwtService jwtService;
    private final String internalServiceKey;

    public JwtAuthenticationFilter(
            JwtService jwtService,
            @Value("${service.internal.key}") String internalServiceKey) {
        this.jwtService = jwtService;
        this.internalServiceKey = internalServiceKey;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {

        String serviceKey = request.getHeader("X-Service-Key");
        if (serviceKey != null && serviceKey.equals(internalServiceKey)) {
            CustomUserPrincipal internal = new CustomUserPrincipal(0L, "internal@system", "Internal Service", "INTERNAL");
            UsernamePasswordAuthenticationToken auth = new UsernamePasswordAuthenticationToken(
                    internal, null, List.of(new SimpleGrantedAuthority("ROLE_INTERNAL"), new SimpleGrantedAuthority("ROLE_OFFICER")));
            SecurityContextHolder.getContext().setAuthentication(auth);
            filterChain.doFilter(request, response);
            return;
        }

        String header = request.getHeader("Authorization");
        if (header != null && header.startsWith("Bearer ")) {
            String token = header.substring(7);
            if (jwtService.isTokenValid(token)) {
                Claims claims = jwtService.parseClaims(token);
                Long userId = ((Number) claims.get("userId")).longValue();
                String email = claims.getSubject();
                String fullName = String.valueOf(claims.get("fullName"));
                String role = String.valueOf(claims.get("role"));

                CustomUserPrincipal principal = new CustomUserPrincipal(userId, email, fullName, role);
                UsernamePasswordAuthenticationToken auth = new UsernamePasswordAuthenticationToken(
                        principal, token, List.of(new SimpleGrantedAuthority("ROLE_" + role)));
                SecurityContextHolder.getContext().setAuthentication(auth);
            }
        }

        filterChain.doFilter(request, response);
    }
}
