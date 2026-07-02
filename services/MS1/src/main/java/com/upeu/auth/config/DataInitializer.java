package com.upeu.auth.config;

import com.upeu.auth.entity.AuthUser;
import com.upeu.auth.entity.AuthUserRole;
import com.upeu.auth.entity.Role;
import com.upeu.auth.repository.AuthUserRepository;
import com.upeu.auth.repository.AuthUserRoleRepository;
import com.upeu.auth.repository.RoleRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;

@Configuration
@Profile("dev")
@RequiredArgsConstructor
public class DataInitializer {

    private final AuthUserRepository authUserRepository;
    private final AuthUserRoleRepository authUserRoleRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;

    @Bean
    ApplicationRunner initAuthUsers() {
        return args -> {
            crearUsuarioDemo("admin@serviya.local", "admin123", "Administrador", "ADMIN");
            crearUsuarioDemo("cliente@serviya.local", "cliente123", "Cliente Demo", "CLIENTE");
            // Usuario demo con ambos roles, util para probar el flujo CLIENTE + TECNICO desde el frontend.
            AuthUser clienteTecnico = crearUsuarioDemo("tecnico@serviya.local", "tecnico123", "Tecnico Demo", "CLIENTE");
            if (clienteTecnico != null) {
                asignarRolSiNoExiste(clienteTecnico, "TECNICO");
            }
        };
    }

    private AuthUser crearUsuarioDemo(String email, String password, String nombre, String role) {
        AuthUser existente = authUserRepository.findByEmail(email).orElse(null);
        if (existente != null) {
            asignarRolSiNoExiste(existente, role);
            return existente;
        }

        AuthUser nuevo = authUserRepository.save(AuthUser.builder()
                .email(email)
                .passwordHash(passwordEncoder.encode(password))
                .nombre(nombre)
                .role(role)
                .enabled(true)
                .mustChangePassword(false)
                .createdAt(Instant.now())
                .updatedAt(null)
                .build());
        asignarRolSiNoExiste(nuevo, role);
        return nuevo;
    }

    private void asignarRolSiNoExiste(AuthUser user, String codigoRol) {
        if (authUserRoleRepository.existsByAuthUser_IdAndRole_Codigo(user.getId(), codigoRol)) {
            return;
        }
        Role role = roleRepository.findByCodigo(codigoRol)
                .orElseThrow(() -> new ResponseStatusException(
                        org.springframework.http.HttpStatus.INTERNAL_SERVER_ERROR,
                        "Rol no sembrado en BD: " + codigoRol));
        authUserRoleRepository.save(AuthUserRole.builder()
                .authUser(user)
                .role(role)
                .assignedAt(Instant.now())
                .build());
    }
}
