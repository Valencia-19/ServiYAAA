package com.upeu.payment.service;

import com.upeu.payment.client.MsNotificationClient;
import com.upeu.payment.client.MsServiceRequestClient;
import com.upeu.payment.client.MsAssignmentClient;
import com.upeu.payment.client.MsAuthClient;
import com.upeu.payment.dto.external.TecnicoIdentityResponse;
import com.upeu.payment.dto.external.SolicitudResponse;
import com.upeu.payment.dto.request.CrearPagoRequest;
import com.upeu.payment.dto.response.PagoResponse;
import com.upeu.payment.entity.Cotizacion;
import com.upeu.payment.entity.EstadoCotizacion;
import com.upeu.payment.entity.Pago;
import com.upeu.payment.entity.TipoPago;
import com.upeu.payment.mapper.PagoMapper;
import com.upeu.payment.repository.CotizacionRepository;
import com.upeu.payment.repository.PagoRepository;
import com.upeu.payment.repository.ComprobantePagoRepository;
import com.upeu.payment.repository.CuentaDesembolsoRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PagoServiceTests {
    @Mock PagoRepository pagoRepository;
    @Mock CotizacionRepository cotizacionRepository;
    @Mock ComprobantePagoRepository comprobantePagoRepository;
    @Mock MsServiceRequestClient solicitudClient;
    @Mock MsNotificationClient notificationClient;
    @Mock MsAssignmentClient assignmentClient;
    @Mock CuentaDesembolsoRepository cuentaDesembolsoRepository;
    @Mock MsAuthClient authClient;

    private PagoService service;

    @BeforeEach
    void setUp() {
        service = new PagoService(
                pagoRepository,
                cotizacionRepository,
                comprobantePagoRepository,
                new BigDecimal("0.08"),
                new PagoMapper(),
                solicitudClient,
                notificationClient,
                assignmentClient,
                cuentaDesembolsoRepository,
                "target/test-desembolsos",
                authClient
        );
        lenient().when(pagoRepository.save(any(Pago.class))).thenAnswer(invocation -> {
            Pago pago = invocation.getArgument(0);
            if (pago.getId() == null) pago.setId(1L);
            return pago;
        });
        lenient().when(comprobantePagoRepository.findByPagoId(any())).thenReturn(Optional.empty());
        TecnicoIdentityResponse tecnico = new TecnicoIdentityResponse(70L, 170L, true, "ACTIVO", "Tecnico");
        lenient().when(assignmentClient.obtenerTecnico(70L)).thenReturn(tecnico);
    }

    @Test
    void pagoTotalUsaMontoDeCotizacionYCalculaOchoPorCiento() {
        CrearPagoRequest request = requestTotal();
        when(pagoRepository.findByIdempotencyKey("checkout-001")).thenReturn(Optional.empty());
        when(solicitudClient.obtenerSolicitud(10L)).thenReturn(solicitud("ASIGNADA"));
        when(cotizacionRepository.findById(20L)).thenReturn(Optional.of(cotizacionAceptada()));

        PagoResponse response = service.crear(request, 101L, false);

        assertThat(response.getMonto()).isEqualByComparingTo("200.00");
        assertThat(response.getComision()).isEqualByComparingTo("16.00");
        assertThat(response.getNeto()).isEqualByComparingTo("184.00");
        assertThat(response.getEstado()).isEqualTo("RETENIDO");
        assertThat(response.getLiberacionProgramadaAt()).isNull();
    }

    @Test
    void repetirIdempotencyKeyDevuelveElMismoPagoSinCobrarOtraVez() {
        Pago existente = Pago.builder()
                .id(7L)
                .clienteAuthUserId(101L)
                .idempotencyKey("checkout-001")
                .tipoPago("TOTAL")
                .monto(new BigDecimal("200.00"))
                .comision(new BigDecimal("16.00"))
                .neto(new BigDecimal("184.00"))
                .costoPasarela(BigDecimal.ZERO)
                .moneda("PEN")
                .build();
        when(pagoRepository.findByIdempotencyKey("checkout-001")).thenReturn(Optional.of(existente));

        PagoResponse response = service.crear(requestTotal(), 101L, false);

        assertThat(response.getId()).isEqualTo(7L);
        verify(solicitudClient, never()).obtenerSolicitud(any());
        verify(pagoRepository, never()).save(any());
    }

    @Test
    void impidePagoAnticipadoAntesDeLaAsignacion() {
        when(pagoRepository.findByIdempotencyKey("checkout-001")).thenReturn(Optional.empty());
        when(solicitudClient.obtenerSolicitud(10L)).thenReturn(solicitud("COTIZACION_ACEPTADA"));
        when(cotizacionRepository.findById(20L)).thenReturn(Optional.of(cotizacionAceptada()));

        assertThatThrownBy(() -> service.crear(requestTotal(), 101L, false))
                .isInstanceOf(ResponseStatusException.class)
                .hasMessageContaining("tecnico acepta la asignacion");
    }

    @Test
    void clienteConfirmaTrabajoYDesembolsoQuedaPendiente() {
        Pago retenido = Pago.builder()
                .id(9L).solicitudId(10L).clienteId(50L).clienteAuthUserId(101L)
                .tecnicoId(70L).tipoPago("TOTAL").estado("RETENIDO")
                .monto(new BigDecimal("200.00")).comision(new BigDecimal("16.00"))
                .neto(new BigDecimal("184.00")).costoPasarela(BigDecimal.ZERO)
                .moneda("PEN").metodo("YAPE_SIMULADO").createdAt(Instant.now()).build();
        when(pagoRepository.findById(9L)).thenReturn(Optional.of(retenido));
        when(solicitudClient.obtenerSolicitud(10L)).thenReturn(solicitud("EN_PROCESO"));

        PagoResponse response = service.confirmarServicio(9L, 101L, false);

        assertThat(response.getEstado()).isEqualTo("DESEMBOLSO_PENDIENTE");
        assertThat(response.getLiquidadoAt()).isNull();
        assertThat(response.getClienteConfirmoAt()).isNotNull();
        verify(solicitudClient).actualizarEstado(org.mockito.ArgumentMatchers.eq(10L), any());
    }

    @Test
    void servicioDePrecioFijoPuedePagarseSinCotizacion() {
        CrearPagoRequest request = requestTotal();
        request.setCotizacionId(null);
        SolicitudResponse solicitud = solicitud("ASIGNADA");
        solicitud.setRequiereCotizacion(false);
        solicitud.setPrecioEstimado(new BigDecimal("90.00"));
        when(pagoRepository.findByIdempotencyKey("checkout-001")).thenReturn(Optional.empty());
        when(solicitudClient.obtenerSolicitud(10L)).thenReturn(solicitud);

        PagoResponse response = service.crear(request, 101L, false);

        assertThat(response.getCotizacionId()).isNull();
        assertThat(response.getMonto()).isEqualByComparingTo("90.00");
        assertThat(response.getEstado()).isEqualTo("RETENIDO");
    }

    @Test
    void clienteSoloListaPagosAsociadosASuIdentidadJwt() {
        when(pagoRepository.findByClienteAuthUserId(101L)).thenReturn(List.of());

        service.listar(999L, null, null, 101L, false);

        verify(pagoRepository).findByClienteAuthUserId(101L);
        verify(pagoRepository, never()).findByClienteId(999L);
    }

    private CrearPagoRequest requestTotal() {
        CrearPagoRequest request = new CrearPagoRequest();
        request.setSolicitudId(10L);
        request.setClienteId(50L);
        request.setTecnicoId(70L);
        request.setCotizacionId(20L);
        request.setMonto(new BigDecimal("1.00"));
        request.setMetodo("YAPE_SIMULADO");
        request.setIdempotencyKey("checkout-001");
        request.setTipoPago(TipoPago.TOTAL);
        request.setReferenciaMetodo("123456");
        request.setTitularMetodo("Cliente ServiYa");
        request.setTipoComprobante("BOLETA");
        request.setTipoDocumento("DNI");
        request.setNumeroDocumento("12345678");
        request.setNombreReceptor("Cliente ServiYa");
        request.setEmailReceptor("cliente@serviya.local");
        return request;
    }

    private SolicitudResponse solicitud(String estado) {
        SolicitudResponse response = new SolicitudResponse();
        response.setId(10L);
        response.setClienteId(50L);
        response.setClienteAuthUserId(101L);
        response.setTecnicoAsignadoId(70L);
        response.setEstado(estado);
        response.setRequiereCotizacion(true);
        return response;
    }

    private Cotizacion cotizacionAceptada() {
        return Cotizacion.builder()
                .id(20L)
                .solicitudId(10L)
                .clienteId(50L)
                .clienteAuthUserId(101L)
                .tecnicoId(70L)
                .estado(EstadoCotizacion.ACEPTADA)
                .total(new BigDecimal("200.00"))
                .tarifaVisita(new BigDecimal("25.00"))
                .moneda("PEN")
                .requiereVisita(false)
                .vigenteHasta(Instant.now().plusSeconds(3600))
                .build();
    }
}
