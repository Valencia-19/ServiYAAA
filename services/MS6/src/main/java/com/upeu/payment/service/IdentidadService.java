package com.upeu.payment.service;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.upeu.payment.dto.response.IdentidadDniResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.server.ResponseStatusException;

@Service
public class IdentidadService {
    private final RestClient restClient;
    private final String token;

    public IdentidadService(
            RestClient.Builder restClientBuilder,
            @Value("${serviya.identidad.decolecta.base-url:https://api.decolecta.com}") String baseUrl,
            @Value("${serviya.identidad.decolecta.token:${DECOLECTA_API_TOKEN:}}") String token
    ) {
        this.restClient = restClientBuilder.baseUrl(baseUrl).build();
        this.token = token;
    }

    public IdentidadDniResponse consultarDni(String dni) {
        String normalizado = dni == null ? "" : dni.replaceAll("\\D", "");
        if (normalizado.length() != 8) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El DNI debe tener 8 digitos");
        }
        if (token == null || token.isBlank()) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "La consulta de DNI no esta configurada. Define DECOLECTA_API_TOKEN.");
        }

        try {
            DecolectaDniResponse response = restClient.get()
                    .uri(uriBuilder -> uriBuilder.path("/v1/reniec/dni")
                            .queryParam("numero", normalizado)
                            .build())
                    .header("Authorization", "Bearer " + token)
                    .retrieve()
                    .body(DecolectaDniResponse.class);
            if (response == null || response.documentNumber() == null) {
                throw new ResponseStatusException(HttpStatus.NOT_FOUND, "No se encontraron datos para el DNI");
            }
            return IdentidadDniResponse.builder()
                    .numeroDocumento(response.documentNumber())
                    .nombres(response.firstName())
                    .apellidoPaterno(response.firstLastName())
                    .apellidoMaterno(response.secondLastName())
                    .nombreCompleto(response.fullName())
                    .proveedor("DECOLECTA")
                    .build();
        } catch (HttpClientErrorException.NotFound ex) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "No se encontraron datos para el DNI");
        } catch (HttpClientErrorException.Unauthorized | HttpClientErrorException.Forbidden ex) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,
                    "El proveedor rechazo las credenciales de consulta de DNI");
        } catch (ResponseStatusException ex) {
            throw ex;
        } catch (RestClientException ex) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,
                    "El proveedor de consulta de DNI no esta disponible");
        }
    }

    private record DecolectaDniResponse(
            @JsonProperty("first_name") String firstName,
            @JsonProperty("first_last_name") String firstLastName,
            @JsonProperty("second_last_name") String secondLastName,
            @JsonProperty("full_name") String fullName,
            @JsonProperty("document_number") String documentNumber
    ) {}
}
