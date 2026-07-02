package com.upeu.servicerequest.client;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.server.ResponseStatusException;

@Component
public class ClienteProfileClient {

    private final RestClient restClient;
    private final String internalToken;

    public ClienteProfileClient(
            @Value("${serviya.user-service-base-url:http://localhost:8082}") String userServiceBaseUrl,
            @Value("${serviya.internal-token:${INTERNAL_SERVICE_TOKEN:}}") String internalToken
    ) {
        this.restClient = RestClient.builder()
                .baseUrl(userServiceBaseUrl)
                .defaultHeader(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
                .build();
        this.internalToken = internalToken;
    }

    public ClienteSummary obtenerClientePorAuthUserId(Long authUserId) {
        try {
            return restClient.get()
                    .uri("/api/v1/clientes/auth/{authUserId}", authUserId)
                    .header("X-Internal-Token", internalToken)
                    .retrieve()
                    .body(ClienteSummary.class);
        } catch (ResponseStatusException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new ResponseStatusException(org.springframework.http.HttpStatus.BAD_GATEWAY,
                    "No se pudo resolver el cliente autenticado en MS2");
        }
    }

    public record ClienteSummary(Long id, Long authUserId, String nombre, String email) {
    }
}
