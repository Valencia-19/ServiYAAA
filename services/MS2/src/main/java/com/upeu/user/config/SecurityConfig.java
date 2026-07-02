package com.upeu.user.config;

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

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Bean
    public OpenAPI customOpenAPI() {
        return new OpenAPI()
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
                        .requestMatchers(new AntPathRequestMatcher("/api/v1/clientes", "POST")).hasAnyAuthority("ADMIN", "ROLE_INTERNAL")
                        .requestMatchers(new AntPathRequestMatcher("/api/v1/clientes", "GET")).hasAuthority("ADMIN")
                        .requestMatchers(new AntPathRequestMatcher("/api/v1/clientes/internal/auth-user-ids", "GET")).hasAuthority("ROLE_INTERNAL")
                        .requestMatchers(new AntPathRequestMatcher("/api/v1/clientes/me")).hasAnyAuthority("ADMIN", "CLIENTE", "ROLE_INTERNAL")
                        .requestMatchers(new AntPathRequestMatcher("/api/v1/clientes/me/favoritos/**")).hasAnyAuthority("ADMIN", "CLIENTE")
                        .requestMatchers(new AntPathRequestMatcher("/api/v1/clientes/auth/*")).hasAnyAuthority("ADMIN", "ROLE_INTERNAL")
                        .requestMatchers(new AntPathRequestMatcher("/api/v1/clientes/*", "DELETE")).hasAuthority("ADMIN")
                        .requestMatchers(new AntPathRequestMatcher("/api/v1/clientes/*/direcciones/**")).hasAnyAuthority("ADMIN", "CLIENTE", "ROLE_INTERNAL")
                        .requestMatchers(new AntPathRequestMatcher("/api/v1/clientes/*/preferencias")).hasAnyAuthority("ADMIN", "CLIENTE", "ROLE_INTERNAL")
                        .requestMatchers(new AntPathRequestMatcher("/api/v1/clientes/*")).hasAnyAuthority("ADMIN", "CLIENTE")
                        .requestMatchers(new AntPathRequestMatcher("/api/v1/usuarios/me/perfil")).hasAnyAuthority("ADMIN", "CLIENTE")
                        .requestMatchers(new AntPathRequestMatcher("/api/v1/usuarios/*/perfil")).hasAnyAuthority("ADMIN", "CLIENTE")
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
