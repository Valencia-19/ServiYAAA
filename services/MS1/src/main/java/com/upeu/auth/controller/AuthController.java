package com.upeu.auth.controller;

import com.upeu.auth.dto.AuthResponse;
import com.upeu.auth.dto.ForgotPasswordRequest;
import com.upeu.auth.dto.LoginRequest;
import com.upeu.auth.dto.RefreshRequest;
import com.upeu.auth.dto.RegisterRequest;
import com.upeu.auth.dto.ResetPasswordRequest;
import com.upeu.auth.dto.ChangePasswordRequest;
import com.upeu.auth.dto.EmailChangeRequestDto;
import com.upeu.auth.entity.AuthUser;
import com.upeu.auth.service.AuthService;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequiredArgsConstructor
public class AuthController {
    private final AuthService authService;

    @PostMapping({"/api/v1/auth/register", "/auth/register"})
    @Operation(security = {})
    public ResponseEntity<Map<String, Object>> register(@Valid @RequestBody RegisterRequest request) {
        AuthUser user = authService.register(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(Map.of(
                "id", user.getId(),
                "email", user.getEmail(),
                "nombre", user.getNombre(),
                "role", user.getRole()
        ));
    }

    @PostMapping({"/api/v1/auth/login", "/auth/login"})
    @Operation(security = {})
    public AuthResponse login(@Valid @RequestBody LoginRequest request) {
        return authService.login(request);
    }

    @GetMapping({"/api/v1/auth/me", "/auth/me"})
    public Map<String, Object> me(@AuthenticationPrincipal Jwt jwt) {
        return Map.of(
                "sub", jwt.getSubject(),
                "uid", jwt.getClaim("uid"),
                "role", jwt.getClaim("role"),
                "roles", jwt.getClaim("roles"),
                "mustChangePassword", Boolean.TRUE.equals(jwt.getClaim("mustChangePassword")),
                "issuer", jwt.getClaimAsString("iss")
        );
    }

    @PostMapping({"/api/v1/auth/refresh", "/auth/refresh"})
    @Operation(security = {})
    public AuthResponse refresh(@Valid @RequestBody RefreshRequest request) {
        return authService.refresh(request.getRefreshToken());
    }

    @PostMapping({"/api/v1/auth/logout", "/auth/logout"})
    public ResponseEntity<Void> logout(@Valid @RequestBody RefreshRequest request) {
        authService.logout(request.getRefreshToken());
        return ResponseEntity.noContent().build();
    }

    @PostMapping({"/api/v1/auth/forgot-password", "/auth/forgot-password"})
    @Operation(security = {})
    public ResponseEntity<Map<String, String>> forgotPassword(@Valid @RequestBody ForgotPasswordRequest request) {
        authService.forgotPassword(request.getEmail());
        return ResponseEntity.ok(Map.of(
                "message", "Si el correo existe, se enviaron instrucciones para recuperar la contrasena."
        ));
    }

    @PostMapping({"/api/v1/auth/reset-password", "/auth/reset-password"})
    @Operation(security = {})
    public ResponseEntity<Map<String, String>> resetPassword(@Valid @RequestBody ResetPasswordRequest request) {
        authService.resetPassword(request.getToken(), request.getNewPassword());
        return ResponseEntity.ok(Map.of("message", "Contrasena actualizada correctamente."));
    }

    @PostMapping({"/api/v1/auth/change-password", "/auth/change-password"})
    public ResponseEntity<Map<String, String>> changePassword(
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody ChangePasswordRequest request
    ) {
        authService.cambiarPassword(uid(jwt), request.getCurrentPassword(), request.getNewPassword());
        return ResponseEntity.ok(Map.of("message", "Contrasena actualizada correctamente. Inicia sesion nuevamente."));
    }

    @PostMapping({"/api/v1/auth/email-change-requests", "/auth/email-change-requests"})
    public Map<String, Object> requestEmailChange(
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody EmailChangeRequestDto request
    ) {
        return authService.solicitarCambioEmail(uid(jwt), request.getCurrentPassword(), request.getNewEmail());
    }

    private Long uid(Jwt jwt) {
        Object uid = jwt == null ? null : jwt.getClaim("uid");
        if (uid == null) {
            throw new org.springframework.web.server.ResponseStatusException(HttpStatus.UNAUTHORIZED, "Usuario no autenticado");
        }
        return Long.valueOf(uid.toString());
    }
}
