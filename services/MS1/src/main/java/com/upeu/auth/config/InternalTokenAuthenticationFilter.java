package com.upeu.auth.config;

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
import java.security.MessageDigest;
import java.util.List;

/**
 * Permite que otros microservicios internos (p.ej. MS3 Technician) llamen a
 * endpoints protegidos de MS1 usando un token compartido en el header
 * X-Internal-Token, en vez de un JWT de usuario. Mismo patron usado en MS3.
 */
@Component
public class InternalTokenAuthenticationFilter extends OncePerRequestFilter {

    private final String internalToken;

    public InternalTokenAuthenticationFilter(
            @Value("${serviya.internal-token:${INTERNAL_SERVICE_TOKEN:}}") String internalToken
    ) {
        this.internalToken = internalToken;
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {
        String headerToken = request.getHeader("X-Internal-Token");
        if (internalToken != null
                && !internalToken.isBlank()
                && headerToken != null
                && MessageDigest.isEqual(
                        internalToken.getBytes(StandardCharsets.UTF_8),
                        headerToken.getBytes(StandardCharsets.UTF_8))
                && SecurityContextHolder.getContext().getAuthentication() == null) {
            var auth = new UsernamePasswordAuthenticationToken(
                    "internal-service",
                    null,
                    List.of(new SimpleGrantedAuthority("ROLE_INTERNAL"))
            );
            SecurityContextHolder.getContext().setAuthentication(auth);
        }
        filterChain.doFilter(request, response);
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String path = request.getRequestURI();
        return !(path.startsWith("/api/v1/auth/internal/") || path.startsWith("/auth/internal/"));
    }
}
