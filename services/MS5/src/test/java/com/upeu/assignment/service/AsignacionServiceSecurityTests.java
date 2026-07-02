package com.upeu.assignment.service;

import com.upeu.assignment.client.MsReviewClient;
import com.upeu.assignment.client.MsServiceRequestClient;
import com.upeu.assignment.client.MsTechnicianClient;
import com.upeu.assignment.dto.TecnicoResponse;
import com.upeu.assignment.mapper.AsignacionMapper;
import com.upeu.assignment.repository.AsignacionBusquedaRepository;
import com.upeu.assignment.repository.AsignacionCandidatoRepository;
import com.upeu.assignment.repository.AsignacionOfertaRepository;
import com.upeu.assignment.repository.AsignacionRepository;
import com.upeu.assignment.repository.ConfigReglaRepository;
import com.upeu.assignment.repository.TecnicoReporteRepository;
import com.upeu.assignment.repository.CotizacionEvaluacionRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.cloud.client.circuitbreaker.CircuitBreakerFactory;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AsignacionServiceSecurityTests {

    @Mock AsignacionRepository asignacionRepository;
    @Mock ConfigReglaRepository configReglaRepository;
    @Mock AsignacionBusquedaRepository busquedaRepository;
    @Mock AsignacionCandidatoRepository candidatoRepository;
    @Mock AsignacionOfertaRepository ofertaRepository;
    @Mock MsTechnicianClient msTechnicianClient;
    @Mock MsServiceRequestClient msServiceRequestClient;
    @Mock MsReviewClient msReviewClient;
    @Mock CircuitBreakerFactory<?, ?> circuitBreakerFactory;
    @Mock AsignacionMapper asignacionMapper;
    @Mock TecnicoReporteRepository tecnicoReporteRepository;
    @Mock CotizacionEvaluacionRepository cotizacionEvaluacionRepository;

    @InjectMocks AsignacionService service;

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void technicianCannotListOffersBelongingToAnotherTechnician() {
        Jwt jwt = new Jwt(
                "token",
                Instant.now(),
                Instant.now().plusSeconds(60),
                Map.of("alg", "none"),
                Map.of("sub", "tech@serviya.test", "uid", 55L));
        SecurityContextHolder.getContext().setAuthentication(new TestingAuthenticationToken(
                jwt,
                null,
                List.of(new SimpleGrantedAuthority("TECNICO"))));

        TecnicoResponse otroTecnico = new TecnicoResponse();
        otroTecnico.setId(9L);
        otroTecnico.setAuthUserId(99L);
        when(msTechnicianClient.listarTecnicos(null, null)).thenReturn(List.of(otroTecnico));

        assertThatThrownBy(() -> service.listarOfertasPorTecnico(9L))
                .isInstanceOf(ResponseStatusException.class)
                .hasMessageContaining("otro tecnico");
    }
}
