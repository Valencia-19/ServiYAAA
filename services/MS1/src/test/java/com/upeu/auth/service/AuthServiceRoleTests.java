package com.upeu.auth.service;

import com.upeu.auth.client.MsNotificationClient;
import com.upeu.auth.client.MsUserClient;
import com.upeu.auth.dto.RegisterRequest;
import com.upeu.auth.entity.AuthUser;
import com.upeu.auth.entity.AuthUserRole;
import com.upeu.auth.entity.Role;
import com.upeu.auth.repository.AuthUserRepository;
import com.upeu.auth.repository.AuthUserRoleRepository;
import com.upeu.auth.repository.EmailChangeRequestRepository;
import com.upeu.auth.repository.PasswordResetTokenRepository;
import com.upeu.auth.repository.RefreshTokenRepository;
import com.upeu.auth.repository.RoleRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthServiceRoleTests {

    @Mock AuthUserRepository authUserRepository;
    @Mock RoleRepository roleRepository;
    @Mock AuthUserRoleRepository authUserRoleRepository;
    @Mock RefreshTokenRepository refreshTokenRepository;
    @Mock PasswordResetTokenRepository passwordResetTokenRepository;
    @Mock EmailChangeRequestRepository emailChangeRequestRepository;
    @Mock PasswordEncoder passwordEncoder;
    @Mock JwtEncoder jwtEncoder;
    @Mock MsUserClient msUserClient;
    @Mock MsNotificationClient msNotificationClient;

    private AuthService authService;

    @BeforeEach
    void setUp() {
        authService = new AuthService(
                authUserRepository, roleRepository, authUserRoleRepository,
                refreshTokenRepository, passwordResetTokenRepository,
                emailChangeRequestRepository,
                passwordEncoder, jwtEncoder, msUserClient, msNotificationClient,
                "serviya", 3600);
    }

    @Test
    void internalEndpointRejectsAdminRole() {
        assertThatThrownBy(() -> authService.asignarRolPorId(10L, "ADMIN"))
                .isInstanceOf(ResponseStatusException.class)
                .hasMessageContaining("TECNICO y TRABAJADOR");
        verifyNoInteractions(authUserRepository, roleRepository, authUserRoleRepository);
    }

    @Test
    void technicianRoleIsAddedWithoutRemovingClientRole() {
        AuthUser user = AuthUser.builder().id(10L).email("user@serviya.test").build();
        Role cliente = Role.builder().id(1L).codigo("CLIENTE").activo(true).createdAt(Instant.now()).build();
        Role tecnico = Role.builder().id(2L).codigo("TECNICO").activo(true).createdAt(Instant.now()).build();

        when(authUserRepository.findById(10L)).thenReturn(Optional.of(user));
        when(authUserRoleRepository.existsByAuthUser_IdAndRole_Codigo(10L, "TECNICO")).thenReturn(false);
        when(roleRepository.findByCodigo("TECNICO")).thenReturn(Optional.of(tecnico));
        when(authUserRoleRepository.findByAuthUser_IdOrderByAssignedAtAsc(10L)).thenReturn(List.of(
                AuthUserRole.builder().authUser(user).role(cliente).assignedAt(Instant.now()).build(),
                AuthUserRole.builder().authUser(user).role(tecnico).assignedAt(Instant.now()).build()));

        assertThat(authService.asignarRolPorId(10L, "TECNICO"))
                .containsExactly("CLIENTE", "TECNICO");
    }

    @Test
    void workerRoleIsAddedWithoutRemovingClientRole() {
        AuthUser user = AuthUser.builder().id(11L).email("worker@serviya.test").build();
        Role cliente = Role.builder().id(1L).codigo("CLIENTE").activo(true).createdAt(Instant.now()).build();
        Role trabajador = Role.builder().id(4L).codigo("TRABAJADOR").activo(true).createdAt(Instant.now()).build();

        when(authUserRepository.findById(11L)).thenReturn(Optional.of(user));
        when(authUserRoleRepository.existsByAuthUser_IdAndRole_Codigo(11L, "TRABAJADOR")).thenReturn(false);
        when(roleRepository.findByCodigo("TRABAJADOR")).thenReturn(Optional.of(trabajador));
        when(authUserRoleRepository.findByAuthUser_IdOrderByAssignedAtAsc(11L)).thenReturn(List.of(
                AuthUserRole.builder().authUser(user).role(cliente).assignedAt(Instant.now()).build(),
                AuthUserRole.builder().authUser(user).role(trabajador).assignedAt(Instant.now()).build()));

        assertThat(authService.asignarRolPorId(11L, " trabajador "))
                .containsExactly("CLIENTE", "TRABAJADOR");
    }

    @Test
    void adminCreatedWorkerHasOnlyWorkerAsInitialRoleAndDoesNotCreateClientProfile() {
        RegisterRequest request = new RegisterRequest(
                "operador@serviya.test", "segura123", "Operador ServiYa");
        Role trabajador = Role.builder()
                .id(4L).codigo("TRABAJADOR").activo(true).createdAt(Instant.now()).build();

        when(authUserRepository.findByEmail(request.getEmail())).thenReturn(Optional.empty());
        when(passwordEncoder.encode(request.getPassword())).thenReturn("hash");
        when(authUserRepository.save(org.mockito.ArgumentMatchers.any(AuthUser.class)))
                .thenAnswer(invocation -> {
                    AuthUser user = invocation.getArgument(0);
                    user.setId(20L);
                    return user;
                });
        when(authUserRoleRepository.existsByAuthUser_IdAndRole_Codigo(20L, "TRABAJADOR")).thenReturn(false);
        when(roleRepository.findByCodigo("TRABAJADOR")).thenReturn(Optional.of(trabajador));

        AuthUser creado = authService.crearTrabajador(request);

        assertThat(creado.getId()).isEqualTo(20L);
        assertThat(creado.getRole()).isEqualTo("TRABAJADOR");
        assertThat(creado.getEmail()).isEqualTo("operador@serviya.test");
        verify(authUserRoleRepository).save(org.mockito.ArgumentMatchers.argThat(asignacion ->
                "TRABAJADOR".equals(asignacion.getRole().getCodigo())));
        verifyNoInteractions(msUserClient, msNotificationClient);
    }
}
