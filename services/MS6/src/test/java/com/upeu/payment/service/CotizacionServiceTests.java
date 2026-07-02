package com.upeu.payment.service;

import com.upeu.payment.client.MsNotificationClient;
import com.upeu.payment.client.MsServiceRequestClient;
import com.upeu.payment.dto.request.CrearCotizacionRequest;
import com.upeu.payment.dto.response.CotizacionResponse;
import com.upeu.payment.entity.Cotizacion;
import com.upeu.payment.entity.EstadoCotizacion;
import com.upeu.payment.entity.ModalidadPrecio;
import com.upeu.payment.mapper.CotizacionMapper;
import com.upeu.payment.repository.CotizacionRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicLong;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CotizacionServiceTests {
    @Mock
    private CotizacionRepository repository;
    @Mock
    private MsNotificationClient notificationClient;
    @Mock
    private MsServiceRequestClient serviceRequestClient;

    private CotizacionService service;

    @BeforeEach
    void setUp() {
        service = new CotizacionService(repository, new CotizacionMapper(), notificationClient, serviceRequestClient);
        AtomicLong sequence = new AtomicLong(1);
        lenient().when(repository.save(any(Cotizacion.class))).thenAnswer(invocation -> {
            Cotizacion c = invocation.getArgument(0);
            if (c.getId() == null) {
                c.setId(sequence.getAndIncrement());
            }
            return c;
        });
    }

    @Test
    void calculaPrecioPorMetroMasMaterialesYDescuento() {
        CrearCotizacionRequest request = requestBase(ModalidadPrecio.METRO);
        request.setCantidad(new BigDecimal("12.500"));
        request.setPrecioUnitario(new BigDecimal("10.00"));
        request.setMateriales(new BigDecimal("40.00"));
        request.setDescuento(new BigDecimal("15.00"));
        when(repository.findTopBySolicitudIdOrderByVersionDesc(10L)).thenReturn(Optional.empty());

        CotizacionResponse response = service.crear(request, 900L);

        assertThat(response.getSubtotal()).isEqualByComparingTo("165.00");
        assertThat(response.getTotal()).isEqualByComparingTo("150.00");
        assertThat(response.getVersion()).isEqualTo(1);
        assertThat(response.getEstado()).isEqualTo(EstadoCotizacion.ENVIADA);
        assertThat(response.getTrabajadorAuthUserId()).isEqualTo(900L);
        verify(serviceRequestClient).actualizarEstado(org.mockito.ArgumentMatchers.eq(10L), any());
    }

    @Test
    void reemplazaLaVersionPendienteAnterior() {
        Cotizacion anterior = Cotizacion.builder()
                .id(5L)
                .solicitudId(10L)
                .version(2)
                .estado(EstadoCotizacion.ENVIADA)
                .build();
        when(repository.findTopBySolicitudIdOrderByVersionDesc(10L)).thenReturn(Optional.of(anterior));

        CotizacionResponse response = service.crear(requestBase(ModalidadPrecio.FIJO), 900L);

        assertThat(anterior.getEstado()).isEqualTo(EstadoCotizacion.REEMPLAZADA);
        assertThat(response.getVersion()).isEqualTo(3);
        verify(repository).save(anterior);
    }

    @Test
    void impideQueOtroClienteAcepteLaCotizacion() {
        Cotizacion cotizacion = cotizacionEnviada();
        when(repository.findById(20L)).thenReturn(Optional.of(cotizacion));

        assertThatThrownBy(() -> service.aceptar(20L, 777L, false))
                .isInstanceOf(ResponseStatusException.class)
                .hasMessageContaining("403 FORBIDDEN");
    }

    @Test
    void clientePropietarioPuedeAceptarLaCotizacionVigente() {
        Cotizacion cotizacion = cotizacionEnviada();
        when(repository.findById(20L)).thenReturn(Optional.of(cotizacion));

        CotizacionResponse response = service.aceptar(20L, 101L, false);

        assertThat(response.getEstado()).isEqualTo(EstadoCotizacion.ACEPTADA);
        assertThat(response.getAceptadaAt()).isNotNull();
        verify(serviceRequestClient).actualizarEstado(org.mockito.ArgumentMatchers.eq(10L), any());
    }

    private CrearCotizacionRequest requestBase(ModalidadPrecio modalidad) {
        CrearCotizacionRequest request = new CrearCotizacionRequest();
        request.setSolicitudId(10L);
        request.setClienteId(50L);
        request.setClienteAuthUserId(101L);
        request.setModalidadPrecio(modalidad);
        request.setDescripcion("Trabajo acordado dentro de ServiYa");
        request.setPrecioUnitario(new BigDecimal("100.00"));
        request.setManoObra(BigDecimal.ZERO);
        request.setMateriales(BigDecimal.ZERO);
        request.setTarifaVisita(new BigDecimal("25.00"));
        request.setDescuento(BigDecimal.ZERO);
        request.setRequiereVisita(false);
        request.setMoneda("PEN");
        request.setVigenteHasta(Instant.now().plusSeconds(3600));
        return request;
    }

    private Cotizacion cotizacionEnviada() {
        return Cotizacion.builder()
                .id(20L)
                .solicitudId(10L)
                .clienteId(50L)
                .clienteAuthUserId(101L)
                .trabajadorAuthUserId(900L)
                .modalidadPrecio(ModalidadPrecio.FIJO)
                .descripcion("Servicio")
                .manoObra(BigDecimal.ZERO)
                .materiales(BigDecimal.ZERO)
                .tarifaVisita(BigDecimal.ZERO)
                .descuento(BigDecimal.ZERO)
                .subtotal(new BigDecimal("100.00"))
                .total(new BigDecimal("100.00"))
                .moneda("PEN")
                .requiereVisita(false)
                .version(1)
                .estado(EstadoCotizacion.ENVIADA)
                .vigenteHasta(Instant.now().plusSeconds(3600))
                .createdAt(Instant.now())
                .build();
    }
}
