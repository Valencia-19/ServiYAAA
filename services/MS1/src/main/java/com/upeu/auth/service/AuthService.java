package com.upeu.auth.service;

import com.upeu.auth.client.MsNotificationClient;
import com.upeu.auth.client.MsUserClient;
import com.upeu.auth.dto.AuthResponse;
import com.upeu.auth.dto.LoginRequest;
import com.upeu.auth.dto.RegisterRequest;
import com.upeu.auth.entity.AuthUser;
import com.upeu.auth.entity.AuthUserRole;
import com.upeu.auth.entity.EmailChangeRequest;
import com.upeu.auth.entity.PasswordResetToken;
import com.upeu.auth.entity.RefreshToken;
import com.upeu.auth.entity.Role;
import com.upeu.auth.repository.AuthUserRepository;
import com.upeu.auth.repository.AuthUserRoleRepository;
import com.upeu.auth.repository.EmailChangeRequestRepository;
import com.upeu.auth.repository.PasswordResetTokenRepository;
import com.upeu.auth.repository.RefreshTokenRepository;
import com.upeu.auth.repository.RoleRepository;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.Base64;
import java.util.List;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

@Service
@Slf4j
public class AuthService {
    private static final List<String> ROLE_PRIORITY = List.of("ADMIN", "TRABAJADOR", "TECNICO", "CLIENTE");
    private static final Set<String> INTERNAL_ASSIGNABLE_ROLES = Set.of("TECNICO", "TRABAJADOR");
    private static final long REFRESH_TOKEN_TTL_SECONDS = 30L * 24 * 60 * 60; // 30 dias
    private static final long PASSWORD_RESET_TTL_SECONDS = 30L * 60; // 30 minutos

    private final AuthUserRepository authUserRepository;
    private final RoleRepository roleRepository;
    private final AuthUserRoleRepository authUserRoleRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final PasswordResetTokenRepository passwordResetTokenRepository;
    private final EmailChangeRequestRepository emailChangeRequestRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtEncoder jwtEncoder;
    private final MsUserClient msUserClient;
    private final MsNotificationClient msNotificationClient;
    private final SecureRandom secureRandom = new SecureRandom();
    private final String issuer;
    private final long ttlSeconds;

    public AuthService(
            AuthUserRepository authUserRepository,
            RoleRepository roleRepository,
            AuthUserRoleRepository authUserRoleRepository,
            RefreshTokenRepository refreshTokenRepository,
            PasswordResetTokenRepository passwordResetTokenRepository,
            EmailChangeRequestRepository emailChangeRequestRepository,
            PasswordEncoder passwordEncoder,
            JwtEncoder jwtEncoder,
            MsUserClient msUserClient,
            MsNotificationClient msNotificationClient,
            @Value("${jwt.issuer:${security.jwt.issuer:${JWT_ISSUER:auth}}}") String issuer,
            @Value("${security.jwt.ttl-seconds:${JWT_TTL_SECONDS:3600}}") long ttlSeconds
    ) {
        this.authUserRepository = authUserRepository;
        this.roleRepository = roleRepository;
        this.authUserRoleRepository = authUserRoleRepository;
        this.refreshTokenRepository = refreshTokenRepository;
        this.passwordResetTokenRepository = passwordResetTokenRepository;
        this.emailChangeRequestRepository = emailChangeRequestRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtEncoder = jwtEncoder;
        this.msUserClient = msUserClient;
        this.msNotificationClient = msNotificationClient;
        this.issuer = issuer;
        this.ttlSeconds = ttlSeconds;
    }

    @Transactional
    public AuthUser register(@Valid RegisterRequest request) {
        if (authUserRepository.findByEmail(request.getEmail()).isPresent()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Email ya registrado");
        }

        AuthUser user = AuthUser.builder()
                .email(request.getEmail())
                .passwordHash(passwordEncoder.encode(request.getPassword()))
                .nombre(request.getNombre())
                .role("CLIENTE")
                .enabled(true)
                .mustChangePassword(false)
                .createdAt(Instant.now())
                .updatedAt(null)
                .build();

        AuthUser savedUser = authUserRepository.save(user);
        asignarRol(savedUser, "CLIENTE");
        crearPerfilCliente(savedUser, request); // si MS2 falla, lanza excepcion y se revierte el registro (ver mas abajo)
        enviarBienvenida(request);
        return savedUser;
    }

    @Transactional
    public AuthUser crearTrabajador(@Valid RegisterRequest request) {
        if (authUserRepository.findByEmail(request.getEmail()).isPresent()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Email ya registrado");
        }

        AuthUser trabajador = AuthUser.builder()
                .email(request.getEmail())
                .passwordHash(passwordEncoder.encode(request.getPassword()))
                .nombre(request.getNombre())
                .role("TRABAJADOR")
                .enabled(true)
                .mustChangePassword(true)
                .createdAt(Instant.now())
                .updatedAt(null)
                .build();

        AuthUser guardado = authUserRepository.save(trabajador);
        asignarRol(guardado, "TRABAJADOR");
        return guardado;
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> listarTrabajadores() {
        return authUserRoleRepository.findUsersByRoleCodigo("TRABAJADOR").stream()
                .map(this::trabajadorResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> listarUsuarios() {
        return authUserRepository.findAll().stream()
                .sorted((left, right) -> right.getCreatedAt().compareTo(left.getCreatedAt()))
                .map(this::usuarioAdminResponse)
                .toList();
    }

    @Transactional
    public Map<String, Object> cambiarEstadoUsuario(Long authUserId, Long adminId, boolean enabled) {
        if (authUserId.equals(adminId) && !enabled) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "No puedes desactivar tu propia cuenta administrativa");
        }
        AuthUser user = requireUser(authUserId);
        user.setEnabled(enabled);
        user.setUpdatedAt(Instant.now());
        authUserRepository.save(user);
        if (!enabled) {
            refreshTokenRepository.revokeAllActiveByAuthUserId(authUserId);
        }
        notificarUsuario(user.getId(), enabled ? "Cuenta reactivada" : "Cuenta desactivada",
                enabled ? "Un administrador reactivo tu acceso a ServiYa."
                        : "Un administrador desactivo temporalmente tu acceso a ServiYa.",
                "ESTADO_CUENTA");
        return usuarioAdminResponse(user);
    }

    @Transactional
    public Map<String, Object> cambiarEstadoTrabajador(Long authUserId, boolean enabled) {
        AuthUser trabajador = requireWorker(authUserId);
        trabajador.setEnabled(enabled);
        trabajador.setUpdatedAt(Instant.now());
        authUserRepository.save(trabajador);
        if (!enabled) {
            refreshTokenRepository.revokeAllActiveByAuthUserId(authUserId);
        }
        notificarUsuario(trabajador.getId(), enabled ? "Cuenta de trabajador reactivada" : "Cuenta de trabajador desactivada",
                enabled ? "Un administrador reactivo tu acceso a ServiYa." : "Un administrador desactivo tu acceso a ServiYa.",
                "ESTADO_CUENTA_TRABAJADOR");
        return trabajadorResponse(trabajador);
    }

    @Transactional
    public Map<String, Object> restablecerPasswordTrabajador(Long authUserId, String temporaryPassword) {
        AuthUser trabajador = requireWorker(authUserId);
        trabajador.setPasswordHash(passwordEncoder.encode(temporaryPassword));
        trabajador.setMustChangePassword(true);
        trabajador.setUpdatedAt(Instant.now());
        authUserRepository.save(trabajador);
        refreshTokenRepository.revokeAllActiveByAuthUserId(authUserId);
        notificarUsuario(trabajador.getId(), "Contrasena temporal asignada",
                "Un administrador restablecio tu contrasena. Debes cambiarla al iniciar sesion.",
                "PASSWORD_RESTABLECIDA");
        return trabajadorResponse(trabajador);
    }

    @Transactional
    public void cambiarPassword(Long authUserId, String currentPassword, String newPassword) {
        AuthUser user = requireUser(authUserId);
        validarPasswordActual(user, currentPassword);
        if (passwordEncoder.matches(newPassword, user.getPasswordHash())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La nueva contrasena debe ser diferente a la actual");
        }
        user.setPasswordHash(passwordEncoder.encode(newPassword));
        user.setMustChangePassword(false);
        user.setUpdatedAt(Instant.now());
        authUserRepository.save(user);
        refreshTokenRepository.revokeAllActiveByAuthUserId(authUserId);
        notificarAdmins("Cambio de contrasena de trabajador",
                "El trabajador " + user.getEmail() + " cambio su contrasena.", "CREDENCIALES_TRABAJADOR");
    }

    @Transactional
    public Map<String, Object> solicitarCambioEmail(Long authUserId, String currentPassword, String newEmail) {
        AuthUser user = requireWorker(authUserId);
        validarPasswordActual(user, currentPassword);
        String email = newEmail.trim().toLowerCase();
        if (user.getEmail().equalsIgnoreCase(email)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El nuevo correo debe ser diferente al actual");
        }
        if (authUserRepository.existsByEmail(email)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "El correo ya esta registrado");
        }
        if (emailChangeRequestRepository.existsByAuthUser_IdAndStatus(authUserId, "PENDIENTE")) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Ya existe una solicitud de cambio de correo pendiente");
        }
        EmailChangeRequest request = emailChangeRequestRepository.save(EmailChangeRequest.builder()
                .authUser(user)
                .currentEmail(user.getEmail())
                .requestedEmail(email)
                .status("PENDIENTE")
                .requestedAt(Instant.now())
                .build());
        notificarAdmins("Solicitud de cambio de correo",
                user.getEmail() + " solicito cambiar su correo a " + email + ".", "CAMBIO_EMAIL_SOLICITADO");
        return emailRequestResponse(request);
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> listarSolicitudesCambioEmail() {
        return emailChangeRequestRepository.findByStatusOrderByRequestedAtAsc("PENDIENTE").stream()
                .map(this::emailRequestResponse)
                .toList();
    }

    @Transactional
    public Map<String, Object> resolverCambioEmail(Long requestId, Long adminId, boolean aprobar) {
        EmailChangeRequest request = emailChangeRequestRepository.findByIdAndStatus(requestId, "PENDIENTE")
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Solicitud pendiente no encontrada"));
        AuthUser user = request.getAuthUser();
        if (aprobar && authUserRepository.existsByEmail(request.getRequestedEmail())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "El correo solicitado ya esta registrado");
        }
        request.setStatus(aprobar ? "APROBADA" : "RECHAZADA");
        request.setResolvedAt(Instant.now());
        request.setResolvedByAuthUserId(adminId);
        if (aprobar) {
            user.setEmail(request.getRequestedEmail());
            user.setUpdatedAt(Instant.now());
            authUserRepository.save(user);
            refreshTokenRepository.revokeAllActiveByAuthUserId(user.getId());
        }
        emailChangeRequestRepository.save(request);
        notificarUsuario(user.getId(), aprobar ? "Cambio de correo aprobado" : "Cambio de correo rechazado",
                aprobar ? "Tu nuevo correo de acceso fue aprobado." : "El administrador rechazo tu solicitud de cambio de correo.",
                "CAMBIO_EMAIL_RESUELTO");
        return emailRequestResponse(request);
    }

    private AuthUser requireWorker(Long authUserId) {
        AuthUser user = requireUser(authUserId);
        if (!authUserRoleRepository.existsByAuthUser_IdAndRole_Codigo(authUserId, "TRABAJADOR")) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Trabajador no encontrado");
        }
        return user;
    }

    private AuthUser requireUser(Long authUserId) {
        return authUserRepository.findById(authUserId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Usuario no encontrado"));
    }

    private void validarPasswordActual(AuthUser user, String currentPassword) {
        if (!passwordEncoder.matches(currentPassword, user.getPasswordHash())) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "La contrasena actual es incorrecta");
        }
    }

    private Map<String, Object> trabajadorResponse(AuthUser user) {
        Map<String, Object> response = new LinkedHashMap<>();
        response.put("id", user.getId());
        response.put("email", user.getEmail());
        response.put("nombre", user.getNombre());
        response.put("enabled", user.getEnabled());
        response.put("mustChangePassword", Boolean.TRUE.equals(user.getMustChangePassword()));
        response.put("createdAt", user.getCreatedAt());
        response.put("updatedAt", user.getUpdatedAt());
        return response;
    }

    private Map<String, Object> usuarioAdminResponse(AuthUser user) {
        Map<String, Object> response = new LinkedHashMap<>();
        response.put("id", user.getId());
        response.put("email", user.getEmail());
        response.put("nombre", user.getNombre());
        response.put("roles", rolesDe(user.getId()));
        response.put("enabled", Boolean.TRUE.equals(user.getEnabled()));
        response.put("mustChangePassword", Boolean.TRUE.equals(user.getMustChangePassword()));
        response.put("createdAt", user.getCreatedAt());
        response.put("updatedAt", user.getUpdatedAt());
        return response;
    }

    private Map<String, Object> emailRequestResponse(EmailChangeRequest request) {
        Map<String, Object> response = new LinkedHashMap<>();
        response.put("id", request.getId());
        response.put("authUserId", request.getAuthUser().getId());
        response.put("nombre", request.getAuthUser().getNombre());
        response.put("currentEmail", request.getCurrentEmail());
        response.put("requestedEmail", request.getRequestedEmail());
        response.put("status", request.getStatus());
        response.put("requestedAt", request.getRequestedAt());
        response.put("resolvedAt", request.getResolvedAt());
        return response;
    }

    private void notificarAdmins(String titulo, String mensaje, String tipo) {
        authUserRoleRepository.findUsersByRoleCodigo("ADMIN").stream()
                .filter(admin -> Boolean.TRUE.equals(admin.getEnabled()))
                .forEach(admin -> notificarUsuario(admin.getId(), titulo, mensaje, tipo));
    }

    private void notificarUsuario(Long authUserId, String titulo, String mensaje, String tipo) {
        try {
            msNotificationClient.crearNotificacion(Map.of(
                    "authUserId", authUserId,
                    "destinatario", "auth-user-" + authUserId,
                    "canal", "APP",
                    "tipo", tipo,
                    "titulo", titulo,
                    "mensaje", mensaje
            ));
        } catch (Exception ex) {
            log.warn("No se pudo crear la notificacion APP para authUserId={}", authUserId, ex);
        }
    }

    /**
     * Asigna un rol adicional a un usuario existente. Es idempotente: si el usuario
     * ya tiene el rol, no hace nada. Pensado para ser invocado desde MS3 cuando el
     * admin aprueba una postulacion de tecnico (el usuario conserva CLIENTE y gana TECNICO).
     */
    @Transactional
    public List<String> asignarRolPorId(Long authUserId, String rolCodigo) {
        String codigo = normalizarRolInterno(rolCodigo);
        if (!INTERNAL_ASSIGNABLE_ROLES.contains(codigo)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "El endpoint interno solo permite gestionar los roles TECNICO y TRABAJADOR");
        }
        AuthUser user = authUserRepository.findById(authUserId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Usuario no encontrado"));
        asignarRol(user, codigo);
        return rolesDe(user.getId());
    }

    @Transactional
    public List<String> quitarRolPorId(Long authUserId, String rolCodigo) {
        String codigo = normalizarRolInterno(rolCodigo);
        if (!INTERNAL_ASSIGNABLE_ROLES.contains(codigo)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "El endpoint interno solo permite gestionar los roles TECNICO y TRABAJADOR");
        }
        AuthUser user = authUserRepository.findById(authUserId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Usuario no encontrado"));
        quitarRol(user, codigo);
        return rolesDe(user.getId());
    }

    private String normalizarRolInterno(String rolCodigo) {
        return rolCodigo == null ? "" : rolCodigo.trim().toUpperCase();
    }
    private void asignarRol(AuthUser user, String rolCodigo) {
        String codigo = rolCodigo.trim().toUpperCase();
        if (authUserRoleRepository.existsByAuthUser_IdAndRole_Codigo(user.getId(), codigo)) {
            return;
        }
        Role role = roleRepository.findByCodigo(codigo)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "Rol invalido: " + codigo));
        authUserRoleRepository.save(AuthUserRole.builder()
                .authUser(user)
                .role(role)
                .assignedAt(Instant.now())
                .build());
    }

    private void quitarRol(AuthUser user, String rolCodigo) {
        String codigo = rolCodigo.trim().toUpperCase();
        authUserRoleRepository.findByAuthUser_IdAndRole_Codigo(user.getId(), codigo)
                .ifPresent(authUserRoleRepository::delete);
    }
    private List<String> rolesDe(Long authUserId) {
        List<String> roles = authUserRoleRepository.findByAuthUser_IdOrderByAssignedAtAsc(authUserId).stream()
                .map(aur -> aur.getRole().getCodigo())
                .distinct()
                .toList();
        if (roles.isEmpty()) {
            return List.of("CLIENTE");
        }
        return roles;
    }

    private String rolPrincipal(List<String> roles) {
        return ROLE_PRIORITY.stream()
                .filter(roles::contains)
                .findFirst()
                .orElse(roles.get(0));
    }

    @Transactional
    public AuthResponse login(@Valid LoginRequest request) {
        String identifier = request.loginIdentifier();
        if (identifier == null || identifier.isBlank() || request.getPassword() == null || request.getPassword().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Email/username y password son obligatorios");
        }

        AuthUser user = authUserRepository.findByEmail(identifier)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Credenciales invalidas"));

        if (Boolean.FALSE.equals(user.getEnabled())) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Usuario deshabilitado");
        }
        if (!passwordEncoder.matches(request.getPassword(), user.getPasswordHash())) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Credenciales invalidas");
        }

        return emitirTokens(user);
    }

    @Transactional
    public AuthResponse refresh(String rawRefreshToken) {
        String hash = sha256(rawRefreshToken);
        RefreshToken stored = refreshTokenRepository.findByTokenHashForUpdate(hash)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Refresh token invalido"));

        if (Boolean.TRUE.equals(stored.getRevoked()) || stored.getExpiresAt().isBefore(Instant.now())) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Refresh token expirado o revocado");
        }
        if (Boolean.FALSE.equals(stored.getAuthUser().getEnabled())) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Usuario deshabilitado");
        }

        // Rotacion: el token usado se revoca y se emite uno nuevo.
        stored.setRevoked(true);
        refreshTokenRepository.save(stored);

        return emitirTokens(stored.getAuthUser());
    }

    @Transactional
    public void logout(String rawRefreshToken) {
        String hash = sha256(rawRefreshToken);
        refreshTokenRepository.findByTokenHashForUpdate(hash).ifPresent(rt -> {
            rt.setRevoked(true);
            refreshTokenRepository.save(rt);
        });
    }

    @Transactional
    public void forgotPassword(String email) {
        // Respuesta deliberadamente generica: no revelamos si el email existe o no.
        authUserRepository.findByEmail(email).ifPresent(user -> {
            passwordResetTokenRepository.invalidateUnusedByAuthUserId(user.getId(), Instant.now());
            String rawToken = generarTokenAleatorio();
            passwordResetTokenRepository.save(PasswordResetToken.builder()
                    .authUser(user)
                    .tokenHash(sha256(rawToken))
                    .expiresAt(Instant.now().plusSeconds(PASSWORD_RESET_TTL_SECONDS))
                    .createdAt(Instant.now())
                    .build());
            enviarTokenRecuperacion(user.getEmail(), rawToken);
        });
    }

    @Transactional
    public void resetPassword(String rawToken, String newPassword) {
        String hash = sha256(rawToken);
        PasswordResetToken token = passwordResetTokenRepository.findByTokenHash(hash)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "Token invalido"));

        if (token.getUsedAt() != null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Token ya utilizado");
        }
        if (token.getExpiresAt().isBefore(Instant.now())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Token expirado");
        }

        AuthUser user = token.getAuthUser();
        user.setPasswordHash(passwordEncoder.encode(newPassword));
        user.setMustChangePassword(false);
        user.setUpdatedAt(Instant.now());
        authUserRepository.save(user);

        token.setUsedAt(Instant.now());
        passwordResetTokenRepository.save(token);
        passwordResetTokenRepository.invalidateUnusedByAuthUserId(user.getId(), Instant.now());
        refreshTokenRepository.revokeAllActiveByAuthUserId(user.getId());
    }

    private AuthResponse emitirTokens(AuthUser user) {
        Instant now = Instant.now();
        Instant exp = now.plusSeconds(ttlSeconds);
        List<String> roles = rolesDe(user.getId());
        String role = rolPrincipal(roles);

        JwsHeader jwsHeader = JwsHeader.with(MacAlgorithm.HS256).build();
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer(issuer)
                .issuedAt(now)
                .expiresAt(exp)
                .subject(user.getEmail())
                .claim("uid", user.getId())
                .claim("role", role)
                .claim("roles", roles)
                .claim("preferred_username", user.getEmail())
                .claim("mustChangePassword", Boolean.TRUE.equals(user.getMustChangePassword()))
                .build();

        String accessToken = jwtEncoder.encode(JwtEncoderParameters.from(jwsHeader, claims)).getTokenValue();
        String rawRefreshToken = generarTokenAleatorio();
        refreshTokenRepository.save(RefreshToken.builder()
                .authUser(user)
                .tokenHash(sha256(rawRefreshToken))
                .expiresAt(now.plusSeconds(REFRESH_TOKEN_TTL_SECONDS))
                .revoked(false)
                .createdAt(now)
                .build());

        return AuthResponse.builder()
                .accessToken(accessToken)
                .token(accessToken)
                .refreshToken(rawRefreshToken)
                .tokenType("Bearer")
                .expiresIn(ttlSeconds)
                .userId(user.getId())
                .username(user.getEmail())
                .email(user.getEmail())
                .role(role)
                .roles(roles)
                .expiresAt(exp)
                .mustChangePassword(Boolean.TRUE.equals(user.getMustChangePassword()))
                .build();
    }

    private String generarTokenAleatorio() {
        byte[] bytes = new byte[32];
        secureRandom.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private String sha256(String value) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(value.getBytes(StandardCharsets.UTF_8));
            return Base64.getUrlEncoder().withoutPadding().encodeToString(hash);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 no disponible", e);
        }
    }

    private void crearPerfilCliente(AuthUser user, RegisterRequest request) {
        // MS2 es obligatorio para completar el registro. La transaccion solo revierte
        // cambios locales de MS1; la llamada remota debe mantenerse idempotente en MS2.
        try {
            msUserClient.crearCliente(Map.of(
                    "authUserId", user.getId(),
                    "nombre", request.getNombre(),
                    "email", request.getEmail(),
                    "telefono", "",
                    "direccion", ""
            ));
        } catch (Exception ex) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "No se pudo completar el registro: el servicio de perfiles no esta disponible. Intenta nuevamente."
            );
        }
    }

    private void enviarBienvenida(RegisterRequest request) {
        try {
            msNotificationClient.crearNotificacion(Map.of(
                    "destinatario", request.getEmail(),
                    "canal", "EMAIL",
                    "titulo", "Bienvenido a ServiYa",
                    "mensaje", "Tu cuenta fue creada correctamente."
            ));
        } catch (Exception ignored) {
            // La notificacion de bienvenida es secundaria.
        }
    }

    private void enviarTokenRecuperacion(String email, String rawToken) {
        try {
            msNotificationClient.crearNotificacion(Map.of(
                    "destinatario", email,
                    "canal", "EMAIL",
                    "titulo", "Recupera tu contrasena - ServiYa",
                    "mensaje", "Usa este codigo para restablecer tu contrasena (valido 30 min): " + rawToken
            ));
        } catch (Exception ex) {
            // La respuesta sigue siendo generica para no revelar si el correo existe.
            log.warn("No se pudo enviar el token de recuperacion a MS8", ex);
        }
    }
}
