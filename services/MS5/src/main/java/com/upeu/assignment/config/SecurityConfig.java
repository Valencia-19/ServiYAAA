package com.upeu.assignment.config;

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

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http,
            InternalTokenAuthenticationFilter internalTokenAuthenticationFilter) throws Exception {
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
                        .requestMatchers(new AntPathRequestMatcher("/api/v1/asignaciones/internal/**")).hasAuthority("ROLE_INTERNAL")
                        .requestMatchers(new AntPathRequestMatcher("/api/v1/asignaciones/instancia", "GET")).hasAuthority("ADMIN")
                        .requestMatchers(new AntPathRequestMatcher("/api/v1/asignaciones/ofertas/tecnico/*", "GET")).hasAnyAuthority("ADMIN", "TECNICO")
                        .requestMatchers(new AntPathRequestMatcher("/api/v1/asignaciones/ofertas/*/detalle", "GET")).hasAnyAuthority("ADMIN", "TECNICO")
                        .requestMatchers(new AntPathRequestMatcher("/api/v1/asignaciones/tecnico/*", "GET")).hasAnyAuthority("ADMIN", "TECNICO")
                        .requestMatchers(new AntPathRequestMatcher("/api/v1/asignaciones/ofertas/*/aceptar", "POST")).hasAnyAuthority("ADMIN", "TECNICO")
                        .requestMatchers(new AntPathRequestMatcher("/api/v1/asignaciones/ofertas/*/rechazar", "POST")).hasAnyAuthority("ADMIN", "TECNICO")
                        .requestMatchers(new AntPathRequestMatcher("/api/v1/asignaciones/cliente/*/candidatos", "GET")).hasAnyAuthority("ADMIN", "CLIENTE")
                        .requestMatchers(new AntPathRequestMatcher("/api/v1/asignaciones/cliente/*/tecnico/*", "POST")).hasAnyAuthority("ADMIN", "CLIENTE")
                        .requestMatchers(new AntPathRequestMatcher("/api/v1/asignaciones/tecnicos/*/historial-publico", "GET")).hasAnyAuthority("ADMIN", "CLIENTE", "TRABAJADOR")
                        .requestMatchers(new AntPathRequestMatcher("/api/v1/asignaciones/reportes", "POST")).hasAuthority("CLIENTE")
                        .requestMatchers(new AntPathRequestMatcher("/api/v1/asignaciones/reportes", "GET")).hasAnyAuthority("ADMIN", "TRABAJADOR")
                        .requestMatchers(new AntPathRequestMatcher("/api/v1/asignaciones/evaluaciones/candidatos/*", "GET")).hasAnyAuthority("ADMIN", "TRABAJADOR")
                        .requestMatchers(new AntPathRequestMatcher("/api/v1/asignaciones/evaluaciones/solicitud/*/tecnico/*", "POST")).hasAnyAuthority("ADMIN", "TRABAJADOR")
                        .requestMatchers(new AntPathRequestMatcher("/api/v1/asignaciones/evaluaciones/solicitud/*", "GET")).hasAnyAuthority("ADMIN", "TRABAJADOR")
                        .requestMatchers(new AntPathRequestMatcher("/api/v1/asignaciones/evaluaciones/tecnico/*", "GET")).hasAnyAuthority("ADMIN", "TECNICO")
                        .requestMatchers(new AntPathRequestMatcher("/api/v1/asignaciones/evaluaciones/*/aceptar", "POST")).hasAnyAuthority("ADMIN", "TECNICO")
                        .requestMatchers(new AntPathRequestMatcher("/api/v1/asignaciones/evaluaciones/*/rechazar", "POST")).hasAnyAuthority("ADMIN", "TECNICO")
                        .requestMatchers(new AntPathRequestMatcher("/api/v1/asignaciones/auto/*", "POST")).hasAnyAuthority("ADMIN", "TRABAJADOR")
                        .requestMatchers(new AntPathRequestMatcher("/api/v1/asignaciones/candidatos/*", "GET")).hasAnyAuthority("ADMIN", "TRABAJADOR")
                        .requestMatchers(new AntPathRequestMatcher("/api/v1/asignaciones/manual/*/tecnico/*", "POST")).hasAnyAuthority("ADMIN", "TRABAJADOR")
                        .requestMatchers(new AntPathRequestMatcher("/api/v1/asignaciones/**")).hasAnyAuthority("ADMIN", "TRABAJADOR")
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
