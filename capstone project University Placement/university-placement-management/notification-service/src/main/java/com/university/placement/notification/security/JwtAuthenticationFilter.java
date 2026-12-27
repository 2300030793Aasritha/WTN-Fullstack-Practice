package com.university.placement.notification.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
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
import java.nio.charset.StandardCharsets;
import java.security.Key;
import java.util.Date;
import java.util.List;

@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private final Key signingKey;
    private final String internalServiceKey;

    public JwtAuthenticationFilter(
            @Value("${jwt.secret}") String secret,
            @Value("${service.internal.key}") String internalServiceKey) {
        this.signingKey = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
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
            try {
                String token = header.substring(7);
                Claims claims = Jwts.parserBuilder().setSigningKey(signingKey).build().parseClaimsJws(token).getBody();
                if (claims.getExpiration().after(new Date())) {
                    Long userId = ((Number) claims.get("userId")).longValue();
                    String email = claims.getSubject();
                    String fullName = String.valueOf(claims.get("fullName"));
                    String role = String.valueOf(claims.get("role"));
                    CustomUserPrincipal principal = new CustomUserPrincipal(userId, email, fullName, role);
                    UsernamePasswordAuthenticationToken auth = new UsernamePasswordAuthenticationToken(
                            principal, token, List.of(new SimpleGrantedAuthority("ROLE_" + role)));
                    SecurityContextHolder.getContext().setAuthentication(auth);
                }
            } catch (Exception ignored) {
            }
        }
        filterChain.doFilter(request, response);
    }
}
