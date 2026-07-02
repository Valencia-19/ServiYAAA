package com.upeu.technician.service;

import com.upeu.technician.client.MsAuthClient;
import com.upeu.technician.client.MsServiceRequestClient;
import com.upeu.technician.dto.request.ActualizarUbicacionRequest;
import com.upeu.technician.entity.Tecnico;
import com.upeu.technician.repository.PostulacionTecnicoRepository;
import com.upeu.technician.repository.TecnicoRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.server.ResponseStatusException;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TecnicoServiceAuthorizationTests {

    @Mock TecnicoRepository tecnicoRepository;
    @Mock PostulacionTecnicoRepository postulacionTecnicoRepository;
    @Mock MsServiceRequestClient msServiceRequestClient;
    @Mock MsAuthClient msAuthClient;

    private TecnicoService tecnicoService;

    @BeforeEach
    void setUp() {
        tecnicoService = new TecnicoService(
                tecnicoRepository,
                postulacionTecnicoRepository,
                msServiceRequestClient,
                msAuthClient
        );
    }

    @Test
    void technicianCannotUpdateAnotherTechniciansLocation() {
        Tecnico tecnico = Tecnico.builder().id(7L).authUserId(42L).build();
        when(tecnicoRepository.findById(7L)).thenReturn(Optional.of(tecnico));

        assertThatThrownBy(() -> tecnicoService.actualizarUbicacion(
                7L, 99L, false, new ActualizarUbicacionRequest(-12.0, -77.0)))
                .isInstanceOf(ResponseStatusException.class)
                .hasMessageContaining("otro tecnico");

        verify(tecnicoRepository, never()).save(tecnico);
    }
}
