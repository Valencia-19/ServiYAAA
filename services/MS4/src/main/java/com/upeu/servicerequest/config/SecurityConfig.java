package com.upeu.servicerequest.config;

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

    private static final AntPathRequestMatcher[] PUBLIC_DOCS = {
            new AntPathRequestMatcher("/swagger-ui.html"),
            new AntPathRequestMatcher("/swagger-ui/**"),
            new AntPathRequestMatcher("/v3/api-docs/**")
    };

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
                .authorizeHttpRequests(auth -> {
                    auth.requestMatchers(new AntPathRequestMatcher("/actuator/health")).permitAll();
                    auth.requestMatchers(new AntPathRequestMatcher("/actuator/info")).permitAll();
                    auth.requestMatchers(new AntPathRequestMatcher("/actuator/prometheus")).permitAll();
                    auth.requestMatchers(new AntPathRequestMatcher("/error")).permitAll();
                    auth.requestMatchers(PUBLIC_DOCS).permitAll();
                    auth.requestMatchers(new AntPathRequestMatcher("/api/v1/categorias", "GET")).hasAnyAuthority("ADMIN", "TRABAJADOR", "CLIENTE", "TECNICO", "ROLE_INTERNAL");
                    auth.requestMatchers(new AntPathRequestMatcher("/api/v1/categorias/**", "GET")).hasAnyAuthority("ADMIN", "TRABAJADOR", "CLIENTE", "TECNICO", "ROLE_INTERNAL");
                    auth.requestMatchers(new AntPathRequestMatcher("/api/v1/solicitudes", "GET")).hasAnyAuthority("ADMIN", "TRABAJADOR", "CLIENTE", "ROLE_INTERNAL");
                    auth.requestMatchers(new AntPathRequestMatcher("/api/v1/solicitudes/*", "GET")).hasAnyAuthority("ADMIN", "TRABAJADOR", "CLIENTE", "ROLE_INTERNAL");
                    auth.requestMatchers(new AntPathRequestMatcher("/api/v1/solicitudes/*/historial", "GET")).hasAnyAuthority("ADMIN", "TRABAJADOR", "CLIENTE", "ROLE_INTERNAL");
                    auth.requestMatchers(new AntPathRequestMatcher("/api/v1/solicitudes/*/archivos", "POST")).hasAnyAuthority("ADMIN", "CLIENTE", "ROLE_INTERNAL");
                    auth.requestMatchers(new AntPathRequestMatcher("/api/v1/solicitudes/*/cancelar", "POST")).hasAnyAuthority("ADMIN", "CLIENTE", "ROLE_INTERNAL");
                    auth.requestMatchers(new AntPathRequestMatcher("/api/v1/solicitudes/*/estado", "PUT")).hasAnyAuthority("ADMIN", "TRABAJADOR", "ROLE_INTERNAL");
                    auth.requestMatchers(new AntPathRequestMatcher("/api/v1/solicitudes", "POST")).hasAnyAuthority("ADMIN", "CLIENTE");
                    auth.requestMatchers(new AntPathRequestMatcher("/api/v1/instancia", "GET")).hasAuthority("ADMIN");
                    auth.requestMatchers(HttpMethod.OPTIONS, "/**").permitAll();
                    auth.anyRequest().hasAuthority("ADMIN");
                })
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
