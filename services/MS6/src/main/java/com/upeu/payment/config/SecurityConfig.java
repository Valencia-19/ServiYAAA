package com.upeu.payment.config;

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
                        .requestMatchers(new AntPathRequestMatcher("/api/v1/cotizaciones", "POST")).hasAnyAuthority("ADMIN", "TRABAJADOR")
                        .requestMatchers(new AntPathRequestMatcher("/api/v1/cotizaciones/internal/**")).hasAuthority("ROLE_INTERNAL")
                        .requestMatchers(new AntPathRequestMatcher("/api/v1/cotizaciones/*/aceptar", "PATCH")).hasAnyAuthority("ADMIN", "CLIENTE")
                        .requestMatchers(new AntPathRequestMatcher("/api/v1/cotizaciones/*/rechazar", "PATCH")).hasAnyAuthority("ADMIN", "CLIENTE")
                        .requestMatchers(new AntPathRequestMatcher("/api/v1/cotizaciones/**")).hasAnyAuthority("ADMIN", "TRABAJADOR", "CLIENTE")
                        .requestMatchers(new AntPathRequestMatcher("/api/v1/cotizaciones")).hasAnyAuthority("ADMIN", "TRABAJADOR", "CLIENTE")
                        .requestMatchers(new AntPathRequestMatcher("/api/v1/cuentas-desembolso/me", "GET")).hasAnyAuthority("ADMIN", "TECNICO")
                        .requestMatchers(new AntPathRequestMatcher("/api/v1/cuentas-desembolso/me", "PUT")).hasAnyAuthority("ADMIN", "TECNICO")
                        .requestMatchers(new AntPathRequestMatcher("/api/v1/cuentas-desembolso/internal/**")).hasAuthority("ROLE_INTERNAL")
                        .requestMatchers(new AntPathRequestMatcher("/api/v1/pagos/tecnico/me", "GET")).hasAnyAuthority("ADMIN", "TECNICO")
                        .requestMatchers(new AntPathRequestMatcher("/api/v1/pagos/desembolsos", "GET")).hasAnyAuthority("ADMIN", "TRABAJADOR")
                        .requestMatchers(new AntPathRequestMatcher("/api/v1/pagos/*/asignar-desembolso", "POST")).hasAnyAuthority("ADMIN", "TRABAJADOR")
                        .requestMatchers(new AntPathRequestMatcher("/api/v1/pagos/*/registrar-desembolso", "POST")).hasAnyAuthority("ADMIN", "TRABAJADOR")
                        .requestMatchers(new AntPathRequestMatcher("/api/v1/pagos/*/comprobante-desembolso", "GET")).hasAnyAuthority("ADMIN", "TRABAJADOR", "CLIENTE", "TECNICO")
                        .requestMatchers(new AntPathRequestMatcher("/api/v1/pagos/*", "DELETE")).hasAuthority("ADMIN")
                        .requestMatchers(new AntPathRequestMatcher("/api/v1/pagos/*", "PUT")).hasAuthority("ADMIN")
                        .requestMatchers(new AntPathRequestMatcher("/api/v1/pagos/*/estado", "PATCH")).hasAnyAuthority("ADMIN", "TRABAJADOR")
                        .requestMatchers(new AntPathRequestMatcher("/api/v1/pagos/**")).hasAnyAuthority("ADMIN", "CLIENTE")
                        .requestMatchers(new AntPathRequestMatcher("/api/v1/pagos")).hasAnyAuthority("ADMIN", "CLIENTE")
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
