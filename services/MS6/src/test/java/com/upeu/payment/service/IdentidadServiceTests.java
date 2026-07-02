package com.upeu.payment.service;

import org.junit.jupiter.api.Test;
import org.springframework.web.client.RestClient;
import org.springframework.web.server.ResponseStatusException;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

class IdentidadServiceTests {
    @Test
    void permiteContinuarSinExponerCredencialesCuandoFaltaElToken() {
        IdentidadService service = new IdentidadService(
                RestClient.builder(), "https://api.decolecta.com", "");

        assertThatThrownBy(() -> service.consultarDni("12345678"))
                .isInstanceOf(ResponseStatusException.class)
                .hasMessageContaining("DECOLECTA_API_TOKEN");
    }
}
