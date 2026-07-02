package com.upeu.technician.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.oauth2.server.resource.web.authentication.BearerTokenAuthenticationFilter;
import org.springframework.security.web.util.matcher.AntPathRequestMatcher;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import io.swagger.v3.oas.models.servers.Server;

import java.util.List;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Bean
    public OpenAPI customOpenAPI() {
        return new OpenAPI()
                .servers(List.of(new Server()
                        .url("http://localhost:7091")
                        .description("Gateway")))
                .addSecurityItem(new SecurityRequirement().addList("BearerAuth"))
                .components(new Components()
                        .addSecuritySchemes("BearerAuth",
                                new SecurityScheme()
                                        .name("BearerAuth")
                                        .type(SecurityScheme.Type.HTTP)
                                        .scheme("bearer")
                                        .bearerFormat("JWT")));
    }

    @Bean
    SecurityFilterChain securityFilterChain(
            HttpSecurity http,
            InternalTokenAuthenticationFilter internalTokenAuthenticationFilter
    ) throws Exception {
        return http
                .csrf(csrf -> csrf.disable())
                .sessionManagement(sm -> sm.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(new AntPathRequestMatcher("/actuator/health")).permitAll()
                        .requestMatchers(new AntPathRequestMatcher("/actuator/info")).permitAll()
                        .requestMatchers(new AntPathRequestMatcher("/actuator/prometheus")).permitAll()
                        .requestMatchers(new AntPathRequestMatcher("/error")).permitAll()
                        .requestMatchers(new AntPathRequestMatcher("/swagger-ui.html")).permitAll()
                        .requestMatchers(new AntPathRequestMatcher("/swagger-ui/**")).permitAll()
                        .requestMatchers(new AntPathRequestMatcher("/v3/api-docs/**")).permitAll()
                        .requestMatchers(new AntPathRequestMatcher("/api/v1/tecnicos/cercanos", "GET")).hasAnyAuthority("ADMIN", "CLIENTE", "ROLE_INTERNAL")
                        .requestMatchers(new AntPathRequestMatcher("/api/v1/tecnicos/me", "GET")).hasAnyAuthority("ADMIN", "TECNICO")
                        .requestMatchers(new AntPathRequestMatcher("/api/v1/tecnicos/promociones/admin", "GET")).hasAuthority("ADMIN")
                        .requestMatchers(new AntPathRequestMatcher("/api/v1/tecnicos/promociones/*/aprobar", "PATCH")).hasAuthority("ADMIN")
                        .requestMatchers(new AntPathRequestMatcher("/api/v1/tecnicos/promociones/*/rechazar", "PATCH")).hasAuthority("ADMIN")
                        .requestMatchers(new AntPathRequestMatcher("/api/v1/tecnicos/promociones/mias", "GET")).hasAuthority("TECNICO")
                        .requestMatchers(new AntPathRequestMatcher("/api/v1/tecnicos/promociones", "POST")).hasAuthority("TECNICO")
                        .requestMatchers(new AntPathRequestMatcher("/api/v1/tecnicos/promociones", "GET")).hasAnyAuthority("ADMIN", "CLIENTE", "TECNICO")
                        .requestMatchers(new AntPathRequestMatcher("/api/v1/tecnicos/*/ranking", "PUT")).hasAnyAuthority("ADMIN", "ROLE_INTERNAL")
                        // --- Flujo de postulacion de tecnico ---
                        .requestMatchers(new AntPathRequestMatcher("/api/v1/tecnicos/postulaciones", "POST")).hasAnyAuthority("CLIENTE", "ADMIN")
                        .requestMatchers(new AntPathRequestMatcher("/api/v1/tecnicos/postulaciones/*/documentos", "POST")).hasAnyAuthority("CLIENTE", "ADMIN")
                        .requestMatchers(new AntPathRequestMatcher("/api/v1/tecnicos/postulaciones/*/documentos/archivo", "POST")).hasAnyAuthority("CLIENTE", "ADMIN")
                        .requestMatchers(new AntPathRequestMatcher("/api/v1/tecnicos/postulaciones/mias", "GET")).hasAnyAuthority("CLIENTE", "ADMIN")
                        .requestMatchers(new AntPathRequestMatcher("/api/v1/tecnicos/postulaciones/*/aprobar", "PUT")).hasAuthority("ADMIN")
                        .requestMatchers(new AntPathRequestMatcher("/api/v1/tecnicos/postulaciones/*/rechazar", "PUT")).hasAuthority("ADMIN")
                        .requestMatchers(new AntPathRequestMatcher("/api/v1/tecnicos/postulaciones", "GET")).hasAuthority("ADMIN")
                        .requestMatchers(new AntPathRequestMatcher("/api/v1/tecnicos/postulaciones/*", "GET")).hasAnyAuthority("CLIENTE", "ADMIN")
                        // --- Perfil propio del tecnico ya aprobado ---
                        .requestMatchers(new AntPathRequestMatcher("/api/v1/tecnicos/*/especialidades/**")).hasAnyAuthority("TECNICO", "ADMIN", "ROLE_INTERNAL")
                        .requestMatchers(new AntPathRequestMatcher("/api/v1/tecnicos/*/disponibilidad/**")).hasAnyAuthority("TECNICO", "ADMIN", "ROLE_INTERNAL")
                        .requestMatchers(new AntPathRequestMatcher("/api/v1/tecnicos/*/ubicacion", "PUT")).hasAnyAuthority("TECNICO", "ADMIN")
                        // --- CRUD administrativo generico (catalogo gestionado por el admin) ---
                        .requestMatchers(new AntPathRequestMatcher("/api/v1/tecnicos", "GET")).hasAnyAuthority("ADMIN", "ROLE_INTERNAL")
                        .requestMatchers(new AntPathRequestMatcher("/api/v1/tecnicos", "POST")).hasAuthority("ADMIN")
                        .requestMatchers(new AntPathRequestMatcher("/api/v1/tecnicos/*", "GET")).hasAnyAuthority("ADMIN", "CLIENTE", "TECNICO")
                        .requestMatchers(new AntPathRequestMatcher("/api/v1/tecnicos/*", "PUT")).hasAnyAuthority("ADMIN", "TECNICO")
                        .requestMatchers(new AntPathRequestMatcher("/api/v1/tecnicos/*", "DELETE")).hasAuthority("ADMIN")
                        .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()
                        .anyRequest().hasAuthority("ADMIN"))
                .addFilterBefore(internalTokenAuthenticationFilter, BearerTokenAuthenticationFilter.class)
                .oauth2ResourceServer(oauth2 -> oauth2.jwt(jwt -> jwt.jwtAuthenticationConverter(jwtAuthenticationConverter())))
                .build();
    }

    @Bean
    JwtAuthenticationConverter jwtAuthenticationConverter() {
        JwtGrantedAuthoritiesConverter grantedAuthoritiesConverter = new JwtGrantedAuthoritiesConverter();
        grantedAuthoritiesConverter.setAuthoritiesClaimName("roles");
        grantedAuthoritiesConverter.setAuthorityPrefix("");

        JwtAuthenticationConverter jwtAuthenticationConverter = new JwtAuthenticationConverter();
        jwtAuthenticationConverter.setJwtGrantedAuthoritiesConverter(grantedAuthoritiesConverter);
        return jwtAuthenticationConverter;
    }
}
