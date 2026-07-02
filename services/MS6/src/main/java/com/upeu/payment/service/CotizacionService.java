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
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class CotizacionService {
    private static final BigDecimal ZERO = new BigDecimal("0.00");

    private final CotizacionRepository cotizacionRepository;
    private final CotizacionMapper cotizacionMapper;
    private final MsNotificationClient msNotificationClient;
    private final MsServiceRequestClient msServiceRequestClient;

    @Transactional
    public CotizacionResponse crear(CrearCotizacionRequest request, Long trabajadorAuthUserId) {
        if (trabajadorAuthUserId == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Trabajador no autenticado");
        }

        Cotizacion anterior = cotizacionRepository.findTopBySolicitudIdOrderByVersionDesc(request.getSolicitudId())
                .orElse(null);
        int version = anterior == null ? 1 : anterior.getVersion() + 1;
        if (anterior != null && anterior.getEstado() == EstadoCotizacion.ENVIADA) {
            anterior.setEstado(EstadoCotizacion.REEMPLAZADA);
            anterior.setUpdatedAt(Instant.now());
            cotizacionRepository.save(anterior);
        }

        Importes importes = calcular(request);
        Instant now = Instant.now();
        Cotizacion cotizacion = Cotizacion.builder()
                .solicitudId(request.getSolicitudId())
                .clienteId(request.getClienteId())
                .clienteAuthUserId(request.getClienteAuthUserId())
                .tecnicoId(request.getTecnicoId())
                .trabajadorAuthUserId(trabajadorAuthUserId)
                .modalidadPrecio(request.getModalidadPrecio())
                .descripcion(request.getDescripcion().trim())
                .cantidad(scale3(request.getCantidad()))
                .unidad(normalize(request.getUnidad()))
                .precioUnitario(money(request.getPrecioUnitario()))
                .manoObra(money(request.getManoObra()))
                .materiales(money(request.getMateriales()))
                .tarifaVisita(money(request.getTarifaVisita()))
                .descuento(money(request.getDescuento()))
                .subtotal(importes.subtotal())
                .total(importes.total())
                .moneda(request.getMoneda() == null ? "PEN" : request.getMoneda().toUpperCase())
                .requiereVisita(Boolean.TRUE.equals(request.getRequiereVisita()))
                .version(version)
                .estado(EstadoCotizacion.ENVIADA)
                .vigenteHasta(request.getVigenteHasta())
                .createdAt(now)
                .updatedAt(null)
                .build();
        Cotizacion saved = cotizacionRepository.save(cotizacion);
        msServiceRequestClient.actualizarEstado(saved.getSolicitudId(), Map.of(
                "estado", "PENDIENTE_COTIZACION",
                "motivo", "Cotizacion version " + saved.getVersion() + " enviada al cliente"
        ));
        notificar(saved, "COTIZACION_RECIBIDA", "Nueva cotizacion",
                "ServiYa registro una nueva cotizacion para tu solicitud " + saved.getSolicitudId());
        return cotizacionMapper.toResponse(saved);
    }

    @Transactional(readOnly = true)
    public CotizacionResponse obtener(Long id, Long authUserId, boolean privileged) {
        Cotizacion cotizacion = ensureCotizacion(id);
        enforceAccess(cotizacion, authUserId, privileged);
        return cotizacionMapper.toResponse(cotizacion);
    }

    @Transactional(readOnly = true)
    public List<CotizacionResponse> listarPorSolicitud(Long solicitudId, Long authUserId, boolean privileged) {
        List<Cotizacion> cotizaciones = cotizacionRepository.findBySolicitudIdOrderByVersionDesc(solicitudId);
        cotizaciones.forEach(c -> enforceAccess(c, authUserId, privileged));
        return cotizaciones.stream().map(cotizacionMapper::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public List<CotizacionResponse> listarMias(Long authUserId) {
        if (authUserId == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Usuario no autenticado");
        }
        return cotizacionRepository.findByClienteAuthUserIdOrderByCreatedAtDesc(authUserId).stream()
                .map(cotizacionMapper::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public CotizacionResponse obtenerAceptadaPorSolicitud(Long solicitudId) {
        Cotizacion cotizacion = cotizacionRepository.findTopBySolicitudIdOrderByVersionDesc(solicitudId)
                .filter(item -> EstadoCotizacion.ACEPTADA.equals(item.getEstado()))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "No existe una cotizacion aceptada para la solicitud"));
        return cotizacionMapper.toResponse(cotizacion);
    }

    @Transactional
    public CotizacionResponse aceptar(Long id, Long clienteAuthUserId, boolean admin) {
        Cotizacion cotizacion = ensureCotizacion(id);
        if (!admin && (clienteAuthUserId == null || !clienteAuthUserId.equals(cotizacion.getClienteAuthUserId()))) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "La cotizacion no pertenece al cliente autenticado");
        }
        ensureEnviadaYVigente(cotizacion);
        cotizacion.setEstado(EstadoCotizacion.ACEPTADA);
        cotizacion.setAceptadaAt(Instant.now());
        cotizacion.setUpdatedAt(Instant.now());
        Cotizacion saved = cotizacionRepository.save(cotizacion);
        msServiceRequestClient.actualizarEstado(saved.getSolicitudId(), Map.of(
                "estado", "COTIZACION_ACEPTADA",
                "motivo", "Cotizacion version " + saved.getVersion() + " aceptada por el cliente"
        ));
        notificar(saved, "COTIZACION_ACEPTADA", "Cotizacion aceptada",
                "La cotizacion de la solicitud " + saved.getSolicitudId() + " fue aceptada");
        return cotizacionMapper.toResponse(saved);
    }

    @Transactional
    public CotizacionResponse rechazar(Long id, Long clienteAuthUserId, boolean admin) {
        Cotizacion cotizacion = ensureCotizacion(id);
        if (!admin && (clienteAuthUserId == null || !clienteAuthUserId.equals(cotizacion.getClienteAuthUserId()))) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "La cotizacion no pertenece al cliente autenticado");
        }
        ensureEnviadaYVigente(cotizacion);
        cotizacion.setEstado(EstadoCotizacion.RECHAZADA);
        cotizacion.setUpdatedAt(Instant.now());
        Cotizacion saved = cotizacionRepository.save(cotizacion);
        notificar(saved, "COTIZACION_RECHAZADA", "Cotizacion rechazada",
                "La cotizacion de la solicitud " + saved.getSolicitudId() + " fue rechazada");
        return cotizacionMapper.toResponse(saved);
    }

    private Importes calcular(CrearCotizacionRequest request) {
        BigDecimal manoObra = money(request.getManoObra());
        BigDecimal materiales = money(request.getMateriales());
        BigDecimal descuento = money(request.getDescuento());
        BigDecimal precioUnitario = money(request.getPrecioUnitario());
        BigDecimal base;

        if (request.getModalidadPrecio() == ModalidadPrecio.UNIDAD || request.getModalidadPrecio() == ModalidadPrecio.METRO) {
            if (request.getCantidad() == null || request.getPrecioUnitario() == null) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Cantidad y precio unitario son obligatorios para esta modalidad");
            }
            base = request.getCantidad().multiply(precioUnitario);
        } else if (request.getModalidadPrecio() == ModalidadPrecio.FIJO) {
            if (request.getPrecioUnitario() == null) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El precio fijo es obligatorio");
            }
            base = precioUnitario;
        } else {
            base = manoObra;
        }

        BigDecimal subtotal = base.add(materiales).setScale(2, RoundingMode.HALF_UP);
        if (descuento.compareTo(subtotal) > 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El descuento no puede superar el subtotal");
        }
        return new Importes(subtotal, subtotal.subtract(descuento).setScale(2, RoundingMode.HALF_UP));
    }

    private void ensureEnviadaYVigente(Cotizacion cotizacion) {
        if (cotizacion.getEstado() != EstadoCotizacion.ENVIADA) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "La cotizacion ya no puede cambiar de estado");
        }
        if (cotizacion.getVigenteHasta().isBefore(Instant.now())) {
            cotizacion.setEstado(EstadoCotizacion.VENCIDA);
            cotizacion.setUpdatedAt(Instant.now());
            cotizacionRepository.save(cotizacion);
            throw new ResponseStatusException(HttpStatus.CONFLICT, "La cotizacion ha vencido");
        }
    }

    private void enforceAccess(Cotizacion cotizacion, Long authUserId, boolean privileged) {
        if (privileged) {
            return;
        }
        if (authUserId == null || (!authUserId.equals(cotizacion.getClienteAuthUserId())
                && !authUserId.equals(cotizacion.getTrabajadorAuthUserId()))) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "No tienes acceso a esta cotizacion");
        }
    }

    private Cotizacion ensureCotizacion(Long id) {
        return cotizacionRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Cotizacion no encontrada"));
    }

    private BigDecimal money(BigDecimal value) {
        return value == null ? ZERO : value.setScale(2, RoundingMode.HALF_UP);
    }

    private BigDecimal scale3(BigDecimal value) {
        return value == null ? null : value.setScale(3, RoundingMode.HALF_UP);
    }

    private String normalize(String value) {
        return value == null || value.isBlank() ? null : value.trim().toUpperCase();
    }

    private void notificar(Cotizacion cotizacion, String tipo, String titulo, String mensaje) {
        try {
            msNotificationClient.crearNotificacion(Map.of(
                    "authUserId", cotizacion.getClienteAuthUserId(),
                    "destinatario", "auth-user-" + cotizacion.getClienteAuthUserId(),
                    "canal", "APP",
                    "tipo", tipo,
                    "titulo", titulo,
                    "mensaje", mensaje
            ));
        } catch (Exception ignored) {
            // La cotizacion se conserva aunque el canal de notificaciones este temporalmente caido.
        }
    }

    private record Importes(BigDecimal subtotal, BigDecimal total) {
    }
}
