package com.upeu.technician.service;

import com.upeu.technician.client.MsAuthClient;
import com.upeu.technician.dto.request.RevisarPostulacionRequest;
import com.upeu.technician.entity.PostulacionTecnico;
import com.upeu.technician.repository.PostulacionDocumentoRepository;
import com.upeu.technician.repository.PostulacionTecnicoRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.server.ResponseStatusException;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PostulacionServiceTests {

    @Mock PostulacionTecnicoRepository postulacionRepository;
    @Mock PostulacionDocumentoRepository documentoRepository;
    @Mock TecnicoService tecnicoService;
    @Mock MsAuthClient msAuthClient;

    private PostulacionService postulacionService;

    @BeforeEach
    void setUp() {
        postulacionService = new PostulacionService(
                postulacionRepository, documentoRepository, tecnicoService, msAuthClient);
    }

    @Test
    void approvalRequiresAtLeastOneDocument() {
        PostulacionTecnico postulacion = PostulacionTecnico.builder()
                .id(5L)
                .authUserId(20L)
                .estado(PostulacionTecnico.PENDIENTE)
                .build();
        when(postulacionRepository.findByIdForUpdate(5L)).thenReturn(Optional.of(postulacion));
        when(documentoRepository.existsByPostulacion_Id(5L)).thenReturn(false);

        assertThatThrownBy(() -> postulacionService.aprobar(
                5L, 1L, new RevisarPostulacionRequest("Documentos revisados")))
                .isInstanceOf(ResponseStatusException.class)
                .hasMessageContaining("al menos un documento");

        verifyNoInteractions(tecnicoService, msAuthClient);
    }
}
