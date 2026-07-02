package com.upeu.gateway.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.method.configuration.EnableReactiveMethodSecurity;
import org.springframework.security.config.web.server.ServerHttpSecurity;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusReactiveJwtDecoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;
import org.springframework.security.oauth2.server.resource.authentication.ReactiveJwtAuthenticationConverterAdapter;
import org.springframework.security.web.server.SecurityWebFilterChain;
import org.springframework.security.web.server.context.NoOpServerSecurityContextRepository;

import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;

@Configuration
@EnableReactiveMethodSecurity
public class SecurityConfig {

    @Bean
    SecurityWebFilterChain springSecurityFilterChain(ServerHttpSecurity http) {
        return http
                .csrf(ServerHttpSecurity.CsrfSpec::disable)
                .securityContextRepository(NoOpServerSecurityContextRepository.getInstance())
                .authorizeExchange(exchange -> exchange
                        .pathMatchers("/actuator/health", "/actuator/info").permitAll()
                        .pathMatchers("/actuator/prometheus").permitAll()
                        .pathMatchers("/swagger-ui.html", "/swagger-ui/**", "/v3/api-docs/**", "/webjars/**", "/docs/**").permitAll()
                        .pathMatchers("/auth/internal/**", "/api/v1/auth/internal/**").denyAll()
                        .pathMatchers(
                                "/auth/login", "/api/v1/auth/login",
                                "/auth/register", "/api/v1/auth/register",
                                "/auth/refresh", "/api/v1/auth/refresh",
                                "/auth/forgot-password", "/api/v1/auth/forgot-password",
                                "/auth/reset-password", "/api/v1/auth/reset-password"
                        ).permitAll()
                        .pathMatchers(HttpMethod.OPTIONS).permitAll()
                        .pathMatchers("/api/v1/auth/admin/**", "/auth/admin/**").hasAuthority("ADMIN")
                        .pathMatchers("/api/v1/usuarios/**").hasAnyAuthority("ADMIN", "CLIENTE")
                        // --- Catalogo MS4: categorias y servicios para admin, tecnico y cliente ---
                        .pathMatchers(HttpMethod.GET, "/api/v1/categorias", "/api/v1/categorias/**").hasAnyAuthority("ADMIN", "CLIENTE", "TECNICO")
                        .pathMatchers(HttpMethod.POST, "/api/v1/categorias", "/api/v1/categorias/**").hasAuthority("ADMIN")
                        .pathMatchers(HttpMethod.PUT, "/api/v1/categorias/**").hasAuthority("ADMIN")
                        .pathMatchers(HttpMethod.DELETE, "/api/v1/categorias/**").hasAuthority("ADMIN")
                        // --- Reglas especificas del flujo de postulacion de tecnico (deben ir ANTES que la regla generica) ---
                        .pathMatchers(HttpMethod.POST, "/api/v1/tecnicos/postulaciones").hasAnyAuthority("CLIENTE", "ADMIN")
                        .pathMatchers(HttpMethod.POST, "/api/v1/tecnicos/postulaciones/*/documentos").hasAnyAuthority("CLIENTE", "TECNICO", "ADMIN")
                        .pathMatchers(HttpMethod.POST, "/api/v1/tecnicos/postulaciones/*/documentos/archivo").hasAnyAuthority("CLIENTE", "TECNICO", "ADMIN")
                        .pathMatchers(HttpMethod.GET, "/api/v1/tecnicos/postulaciones/documentos/archivo/*").hasAnyAuthority("CLIENTE", "TECNICO", "ADMIN")
                        .pathMatchers(HttpMethod.GET, "/api/v1/tecnicos/postulaciones/mias").hasAnyAuthority("CLIENTE", "TECNICO", "ADMIN")
                        .pathMatchers(HttpMethod.PUT, "/api/v1/tecnicos/postulaciones/*/aprobar").hasAuthority("ADMIN")
                        .pathMatchers(HttpMethod.PUT, "/api/v1/tecnicos/postulaciones/*/rechazar").hasAuthority("ADMIN")
                        .pathMatchers(HttpMethod.GET, "/api/v1/tecnicos/postulaciones").hasAuthority("ADMIN")
                        .pathMatchers(HttpMethod.GET, "/api/v1/tecnicos/postulaciones/*").hasAnyAuthority("CLIENTE", "TECNICO", "ADMIN")
                        // --- Promociones: el tecnico propone y el administrador aprueba el envio masivo ---
                        .pathMatchers(HttpMethod.POST, "/api/v1/tecnicos/promociones").hasAuthority("TECNICO")
                        .pathMatchers(HttpMethod.GET, "/api/v1/tecnicos/promociones/mias").hasAuthority("TECNICO")
                        .pathMatchers(HttpMethod.GET, "/api/v1/tecnicos/promociones/admin").hasAuthority("ADMIN")
                        .pathMatchers(HttpMethod.PATCH, "/api/v1/tecnicos/promociones/*/aprobar", "/api/v1/tecnicos/promociones/*/rechazar").hasAuthority("ADMIN")
                        .pathMatchers(HttpMethod.GET, "/api/v1/tecnicos/promociones").hasAnyAuthority("CLIENTE", "TECNICO", "ADMIN")
                        // --- Perfil propio del tecnico ya aprobado: especialidades, disponibilidad, ubicacion ---
                        .pathMatchers(HttpMethod.GET, "/api/v1/tecnicos/me").hasAnyAuthority("TECNICO", "ADMIN")
                        .pathMatchers("/api/v1/tecnicos/*/especialidades/**").hasAnyAuthority("TECNICO", "ADMIN")
                        .pathMatchers("/api/v1/tecnicos/*/disponibilidad/**").hasAnyAuthority("TECNICO", "ADMIN")
                        .pathMatchers(HttpMethod.PUT, "/api/v1/tecnicos/*/ubicacion").hasAnyAuthority("TECNICO", "ADMIN")
                        .pathMatchers(HttpMethod.GET, "/api/v1/tecnicos/resumen-admin").hasAuthority("ADMIN")
                        .pathMatchers(HttpMethod.GET, "/api/v1/tecnicos").hasAuthority("ADMIN")
                        .pathMatchers(HttpMethod.PUT, "/api/v1/tecnicos/*").hasAnyAuthority("ADMIN", "TECNICO")
                        // --- CRUD administrativo generico de tecnicos (catalogo, gestion por el admin) ---
                        .pathMatchers(HttpMethod.POST, "/api/v1/tecnicos/**").hasAuthority("ADMIN")
                        .pathMatchers(HttpMethod.PUT, "/api/v1/tecnicos/**").hasAuthority("ADMIN")
                        .pathMatchers(HttpMethod.DELETE, "/api/v1/tecnicos/**").hasAuthority("ADMIN")
                        .pathMatchers(HttpMethod.GET, "/api/v1/tecnicos/**").hasAnyAuthority("ADMIN", "CLIENTE", "TECNICO")
                        .pathMatchers(HttpMethod.DELETE, "/api/v1/clientes/**").hasAuthority("ADMIN")
                        .pathMatchers("/api/v1/clientes/**").hasAnyAuthority("ADMIN", "CLIENTE")
                        .pathMatchers(HttpMethod.GET, "/api/v1/solicitudes/**").hasAnyAuthority("ADMIN", "TRABAJADOR", "CLIENTE")
                        .pathMatchers(HttpMethod.PUT, "/api/v1/solicitudes/*/estado").hasAnyAuthority("ADMIN", "TRABAJADOR")
                        .pathMatchers("/api/v1/solicitudes/**").hasAnyAuthority("ADMIN", "CLIENTE")
                        .pathMatchers(HttpMethod.POST, "/api/v1/asignaciones/auto/*").hasAnyAuthority("ADMIN", "TRABAJADOR")
                        .pathMatchers(HttpMethod.GET, "/api/v1/asignaciones/candidatos/*").hasAnyAuthority("ADMIN", "TRABAJADOR")
                        .pathMatchers(HttpMethod.POST, "/api/v1/asignaciones/manual/*/tecnico/*").hasAnyAuthority("ADMIN", "TRABAJADOR")
                        .pathMatchers(HttpMethod.GET, "/api/v1/asignaciones/ofertas/tecnico/*").hasAnyAuthority("ADMIN", "TECNICO")
                        .pathMatchers(HttpMethod.GET, "/api/v1/asignaciones/ofertas/*/detalle").hasAnyAuthority("ADMIN", "TECNICO")
                        .pathMatchers(HttpMethod.GET, "/api/v1/asignaciones/tecnico/*").hasAnyAuthority("ADMIN", "TECNICO")
                        .pathMatchers(HttpMethod.POST, "/api/v1/asignaciones/ofertas/*/aceptar").hasAnyAuthority("ADMIN", "TECNICO")
                        .pathMatchers(HttpMethod.POST, "/api/v1/asignaciones/ofertas/*/rechazar").hasAnyAuthority("ADMIN", "TECNICO")
                        .pathMatchers(HttpMethod.GET, "/api/v1/asignaciones/cliente/*/candidatos").hasAnyAuthority("ADMIN", "CLIENTE")
                        .pathMatchers(HttpMethod.POST, "/api/v1/asignaciones/cliente/*/tecnico/*").hasAnyAuthority("ADMIN", "CLIENTE")
                        .pathMatchers(HttpMethod.GET, "/api/v1/asignaciones/tecnicos/*/historial-publico").hasAnyAuthority("ADMIN", "CLIENTE", "TRABAJADOR")
                        .pathMatchers(HttpMethod.POST, "/api/v1/asignaciones/reportes").hasAuthority("CLIENTE")
                        .pathMatchers(HttpMethod.GET, "/api/v1/asignaciones/reportes").hasAnyAuthority("ADMIN", "TRABAJADOR")
                        .pathMatchers(HttpMethod.GET, "/api/v1/asignaciones/evaluaciones/candidatos/*").hasAnyAuthority("ADMIN", "TRABAJADOR")
                        .pathMatchers(HttpMethod.POST, "/api/v1/asignaciones/evaluaciones/solicitud/*/tecnico/*").hasAnyAuthority("ADMIN", "TRABAJADOR")
                        .pathMatchers(HttpMethod.GET, "/api/v1/asignaciones/evaluaciones/solicitud/*").hasAnyAuthority("ADMIN", "TRABAJADOR")
                        .pathMatchers(HttpMethod.GET, "/api/v1/asignaciones/evaluaciones/tecnico/*").hasAnyAuthority("ADMIN", "TECNICO")
                        .pathMatchers(HttpMethod.POST, "/api/v1/asignaciones/evaluaciones/*/aceptar", "/api/v1/asignaciones/evaluaciones/*/rechazar").hasAnyAuthority("ADMIN", "TECNICO")
                        .pathMatchers("/api/v1/asignaciones/**").hasAnyAuthority("ADMIN", "TRABAJADOR")
                        .pathMatchers(HttpMethod.POST, "/api/v1/cotizaciones").hasAnyAuthority("ADMIN", "TRABAJADOR")
                        .pathMatchers(HttpMethod.PATCH, "/api/v1/cotizaciones/*/aceptar", "/api/v1/cotizaciones/*/rechazar").hasAnyAuthority("ADMIN", "CLIENTE")
                        .pathMatchers("/api/v1/cotizaciones/**").hasAnyAuthority("ADMIN", "TRABAJADOR", "CLIENTE")
                        .pathMatchers(HttpMethod.GET, "/api/v1/cuentas-desembolso/me").hasAnyAuthority("ADMIN", "TECNICO")
                        .pathMatchers(HttpMethod.PUT, "/api/v1/cuentas-desembolso/me").hasAnyAuthority("ADMIN", "TECNICO")
                        .pathMatchers(HttpMethod.GET, "/api/v1/pagos/tecnico/me").hasAnyAuthority("ADMIN", "TECNICO")
                        .pathMatchers(HttpMethod.GET, "/api/v1/pagos/desembolsos").hasAnyAuthority("ADMIN", "TRABAJADOR")
                        .pathMatchers(HttpMethod.POST, "/api/v1/pagos/*/asignar-desembolso", "/api/v1/pagos/*/registrar-desembolso").hasAnyAuthority("ADMIN", "TRABAJADOR")
                        .pathMatchers(HttpMethod.GET, "/api/v1/pagos/*/comprobante-desembolso").hasAnyAuthority("ADMIN", "TRABAJADOR", "CLIENTE", "TECNICO")
                        .pathMatchers("/api/v1/pagos/**").hasAnyAuthority("ADMIN", "CLIENTE")
                        .pathMatchers("/api/v1/reviews/**").hasAnyAuthority("ADMIN", "CLIENTE")
                        .pathMatchers(HttpMethod.POST, "/api/v1/notificaciones").hasAuthority("ADMIN")
                        .pathMatchers(HttpMethod.POST, "/api/v1/notificaciones/**").hasAuthority("ADMIN")
                        .pathMatchers(HttpMethod.PATCH, "/api/v1/notificaciones/*/leida").hasAnyAuthority("ADMIN", "TRABAJADOR", "CLIENTE", "TECNICO")
                        .pathMatchers(HttpMethod.GET, "/api/v1/notificaciones").hasAnyAuthority("ADMIN", "TRABAJADOR", "CLIENTE", "TECNICO")
                        .pathMatchers(HttpMethod.GET, "/api/v1/notificaciones/**").hasAnyAuthority("ADMIN", "TRABAJADOR", "CLIENTE", "TECNICO")
                        .anyExchange().authenticated()
                )
                .oauth2ResourceServer(oauth2 -> oauth2.jwt(jwt -> jwt.jwtAuthenticationConverter(jwtAuthenticationConverter())))
                .build();
    }

    @Bean
    NimbusReactiveJwtDecoder jwtDecoder(JwtProperties jwtProperties) {
        byte[] keyBytes = jwtProperties.getSecret().getBytes(StandardCharsets.UTF_8);
        SecretKeySpec secretKey = new SecretKeySpec(keyBytes, "HmacSHA256");
        NimbusReactiveJwtDecoder decoder = NimbusReactiveJwtDecoder.withSecretKey(secretKey).build();
        decoder.setJwtValidator(JwtValidators.createDefaultWithIssuer(jwtProperties.getIssuer()));
        return decoder;
    }

    @Bean
    ReactiveJwtAuthenticationConverterAdapter jwtAuthenticationConverter() {
        JwtGrantedAuthoritiesConverter grantedAuthoritiesConverter = new JwtGrantedAuthoritiesConverter();
        grantedAuthoritiesConverter.setAuthoritiesClaimName("roles");
        grantedAuthoritiesConverter.setAuthorityPrefix("");

        JwtAuthenticationConverter jwtAuthenticationConverter = new JwtAuthenticationConverter();
        jwtAuthenticationConverter.setJwtGrantedAuthoritiesConverter(grantedAuthoritiesConverter);

        return new ReactiveJwtAuthenticationConverterAdapter(jwtAuthenticationConverter);
    }
}
