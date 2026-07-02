package com.upeu.notification.service;

import com.upeu.notification.dto.request.CrearNotificacionRequest;
import com.upeu.notification.dto.response.NotificacionResponse;
import com.upeu.notification.entity.Notificacion;
import com.upeu.notification.mapper.NotificacionMapper;
import com.upeu.notification.repository.NotificacionRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class NotificacionServiceTests {
    @Mock
    private NotificacionRepository repository;

    private NotificacionService service;

    @BeforeEach
    void setUp() {
        service = new NotificacionService(repository, new NotificacionMapper());
        lenient().when(repository.save(any(Notificacion.class))).thenAnswer(invocation -> {
            Notificacion n = invocation.getArgument(0);
            if (n.getId() == null) {
                n.setId(1L);
            }
            return n;
        });
    }

    @Test
    void notificacionAppQuedaDisponibleEnLaBandeja() {
        CrearNotificacionRequest request = request("APP");

        NotificacionResponse response = service.crear(request);

        assertThat(response.getAuthUserId()).isEqualTo(101L);
        assertThat(response.getTipo()).isEqualTo("PAGO_CONFIRMADO");
        assertThat(response.getEstado()).isEqualTo("ENVIADA");
        assertThat(response.getSentAt()).isNotNull();
    }

    @Test
    void canalExternoQuedaPendienteHastaQueUnProveedorLoProcese() {
        NotificacionResponse response = service.crear(request("EMAIL"));

        assertThat(response.getEstado()).isEqualTo("PENDIENTE");
        assertThat(response.getSentAt()).isNull();
    }

    @Test
    void listaSoloLaBandejaDelUsuarioAutenticado() {
        when(repository.findByAuthUserIdOrderByCreatedAtDesc(101L))
                .thenReturn(List.of(notificacion(101L)));

        List<NotificacionResponse> response = service.listarMias(101L);

        assertThat(response).hasSize(1);
        assertThat(response.get(0).getAuthUserId()).isEqualTo(101L);
    }

    @Test
    void impideMarcarComoLeidaLaNotificacionDeOtroUsuario() {
        when(repository.findById(1L)).thenReturn(Optional.of(notificacion(101L)));

        assertThatThrownBy(() -> service.marcarLeida(1L, 202L, false))
                .isInstanceOf(ResponseStatusException.class)
                .hasMessageContaining("403 FORBIDDEN");
    }

    private CrearNotificacionRequest request(String canal) {
        CrearNotificacionRequest request = new CrearNotificacionRequest();
        request.setAuthUserId(101L);
        request.setDestinatario("auth-user-101");
        request.setCanal(canal);
        request.setTipo("PAGO_CONFIRMADO");
        request.setTitulo("Pago registrado");
        request.setMensaje("El pago fue registrado correctamente");
        return request;
    }

    private Notificacion notificacion(Long authUserId) {
        return Notificacion.builder()
                .id(1L)
                .authUserId(authUserId)
                .destinatario("auth-user-" + authUserId)
                .canal("APP")
                .tipo("GENERAL")
                .titulo("Aviso")
                .mensaje("Mensaje")
                .estado("ENVIADA")
                .createdAt(Instant.now())
                .sentAt(Instant.now())
                .build();
    }
}
