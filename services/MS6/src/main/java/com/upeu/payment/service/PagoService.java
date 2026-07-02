package com.upeu.payment.service;

import com.upeu.payment.client.MsNotificationClient;
import com.upeu.payment.client.MsServiceRequestClient;
import com.upeu.payment.client.MsAssignmentClient;
import com.upeu.payment.client.MsAuthClient;
import com.upeu.payment.dto.external.SolicitudResponse;
import com.upeu.payment.dto.request.ActualizarEstadoPagoRequest;
import com.upeu.payment.dto.request.ActualizarPagoRequest;
import com.upeu.payment.dto.request.CrearPagoRequest;
import com.upeu.payment.dto.response.PagoResponse;
import com.upeu.payment.dto.response.ComprobantePagoResponse;
import com.upeu.payment.dto.response.ComprobanteDesembolsoResponse;
import com.upeu.payment.dto.response.CuentaDesembolsoResponse;
import com.upeu.payment.entity.ComprobantePago;
import com.upeu.payment.entity.Cotizacion;
import com.upeu.payment.entity.EstadoCotizacion;
import com.upeu.payment.entity.Pago;
import com.upeu.payment.entity.CuentaDesembolso;
import com.upeu.payment.entity.TipoPago;
import com.upeu.payment.exception.PagoNotFoundException;
import com.upeu.payment.mapper.PagoMapper;
import com.upeu.payment.repository.CotizacionRepository;
import com.upeu.payment.repository.PagoRepository;
import com.upeu.payment.repository.ComprobantePagoRepository;
import com.upeu.payment.repository.CuentaDesembolsoRepository;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.nio.file.*;
import java.io.IOException;
import java.util.UUID;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;

@Service
public class PagoService {
    private static final Map<String, Set<String>> TRANSICIONES = Map.of(
            "CAPTURADO", Set.of("LIBERACION_PENDIENTE", "REEMBOLSADO"),
            "ADELANTO_PAGADO", Set.of("REEMBOLSADO"),
            "LIBERACION_PENDIENTE", Set.of("LIQUIDADO", "REEMBOLSADO"),
            "RETENIDO", Set.of("DESEMBOLSO_PENDIENTE", "REEMBOLSADO"),
            "DESEMBOLSO_PENDIENTE", Set.of("DESEMBOLSO_EN_REVISION", "REEMBOLSADO"),
            "DESEMBOLSO_EN_REVISION", Set.of("LIQUIDADO", "DESEMBOLSO_PENDIENTE", "REEMBOLSADO"),
            "LIQUIDADO", Set.of("REEMBOLSADO")
    );

    private final PagoRepository pagoRepository;
    private final CotizacionRepository cotizacionRepository;
    private final ComprobantePagoRepository comprobantePagoRepository;
    private final BigDecimal comisionPorcentaje;
    private final PagoMapper pagoMapper;
    private final MsServiceRequestClient msServiceRequestClient;
    private final MsNotificationClient msNotificationClient;
    private final MsAssignmentClient msAssignmentClient;
    private final CuentaDesembolsoRepository cuentaDesembolsoRepository;
    private final String uploadDir;
    private final MsAuthClient msAuthClient;

    public PagoService(
            PagoRepository pagoRepository,
            CotizacionRepository cotizacionRepository,
            ComprobantePagoRepository comprobantePagoRepository,
            @Value("${serviya.comision.porcentaje:${SERVIYA_COMISION_PORCENTAJE:0.08}}") BigDecimal comisionPorcentaje,
            PagoMapper pagoMapper,
            MsServiceRequestClient msServiceRequestClient,
            MsNotificationClient msNotificationClient,
            MsAssignmentClient msAssignmentClient,
            CuentaDesembolsoRepository cuentaDesembolsoRepository,
            @Value("${serviya.files.payout-dir:uploads/ms6-desembolsos}") String uploadDir,
            MsAuthClient msAuthClient
    ) {
        this.pagoRepository = pagoRepository;
        this.cotizacionRepository = cotizacionRepository;
        this.comprobantePagoRepository = comprobantePagoRepository;
        this.comisionPorcentaje = comisionPorcentaje;
        this.pagoMapper = pagoMapper;
        this.msServiceRequestClient = msServiceRequestClient;
        this.msNotificationClient = msNotificationClient;
        this.msAssignmentClient = msAssignmentClient;
        this.cuentaDesembolsoRepository = cuentaDesembolsoRepository;
        this.uploadDir = uploadDir;
        this.msAuthClient = msAuthClient;
    }

    @Transactional
    public PagoResponse crear(@Valid CrearPagoRequest request, Long authUserId, boolean admin) {
        Pago existente = pagoRepository.findByIdempotencyKey(request.getIdempotencyKey().trim()).orElse(null);
        if (existente != null) {
            enforceOwnership(existente, authUserId, admin);
            return toPagoResponse(existente);
        }

        TipoPago tipo = request.getTipoPago() == null ? TipoPago.TOTAL : request.getTipoPago();
        SolicitudResponse solicitud = validarConsistenciaSolicitud(request, tipo);
        if (!admin && (authUserId == null || solicitud.getClienteAuthUserId() == null
                || !authUserId.equals(solicitud.getClienteAuthUserId()))) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "La solicitud no pertenece al cliente autenticado");
        }

        Cotizacion cotizacion = validarCotizacion(request, tipo, solicitud);
        BigDecimal monto = montoSeguro(request, cotizacion, solicitud, tipo);
        validarEstadoSolicitudParaPago(solicitud, tipo);
        validarPagoDuplicado(request.getSolicitudId(), tipo);
        validarDatosCheckout(request);

        Pago pago = Pago.builder()
                .solicitudId(request.getSolicitudId())
                .clienteId(request.getClienteId())
                .clienteAuthUserId(solicitud.getClienteAuthUserId())
                .tecnicoId(request.getTecnicoId())
                .tecnicoAuthUserId(resolverTecnicoAuthUserId(request.getTecnicoId()))
                .cotizacionId(cotizacion == null ? null : cotizacion.getId())
                .idempotencyKey(request.getIdempotencyKey().trim())
                .tipoPago(tipo.name())
                .metodo(request.getMetodo().trim().toUpperCase())
                .referenciaMetodo(limpiar(request.getReferenciaMetodo()))
                .titularMetodo(limpiar(request.getTitularMetodo()))
                .estado(tipo == TipoPago.VISITA ? "CAPTURADO" : "RETENIDO")
                .costoPasarela(BigDecimal.ZERO.setScale(2))
                .moneda(cotizacion == null ? "PEN" : cotizacion.getMoneda())
                .createdAt(Instant.now())
                .updatedAt(null)
                .build();
        aplicarMontos(pago, monto, tipo);
        Pago saved = pagoRepository.save(pago);
        crearComprobante(saved, request);
        enviarNotificacionPago(saved);
        return toPagoResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<PagoResponse> listar(Long clienteId, Long tecnicoId, String estado, Long authUserId, boolean admin) {
        List<Pago> pagos;
        if (!admin) {
            if (authUserId == null) {
                throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Usuario no autenticado");
            }
            pagos = pagoRepository.findByClienteAuthUserId(authUserId);
        } else if (clienteId != null) {
            pagos = pagoRepository.findByClienteId(clienteId);
        } else if (tecnicoId != null) {
            pagos = pagoRepository.findByTecnicoId(tecnicoId);
        } else if (estado != null && !estado.isBlank()) {
            pagos = pagoRepository.findByEstadoIgnoreCase(estado);
        } else {
            pagos = pagoRepository.findAll();
        }
        return pagos.stream().map(this::toPagoResponse).toList();
    }

    @Transactional(readOnly = true)
    public PagoResponse obtener(Long id, Long authUserId, boolean admin) {
        Pago pago = pagoRepository.findById(id)
                .orElseThrow(() -> new PagoNotFoundException("Pago no encontrado"));
        enforceOwnership(pago, authUserId, admin);
        return toPagoResponse(pago);
    }

    @Transactional(readOnly = true)
    public ComprobantePagoResponse obtenerComprobante(Long pagoId, Long authUserId, boolean admin) {
        Pago pago = pagoRepository.findById(pagoId)
                .orElseThrow(() -> new PagoNotFoundException("Pago no encontrado"));
        enforceOwnership(pago, authUserId, admin);
        ComprobantePago comprobante = comprobantePagoRepository.findByPagoId(pagoId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Comprobante no encontrado"));
        return toComprobanteResponse(comprobante);
    }

    @Transactional(readOnly = true)
    public boolean existe(Long id) {
        return pagoRepository.existsById(id);
    }

    @Transactional(readOnly = true)
    public List<PagoResponse> listarPorSolicitud(Long solicitudId, Long authUserId, boolean admin) {
        List<Pago> pagos = pagoRepository.findBySolicitudId(solicitudId);
        pagos.forEach(p -> enforceOwnership(p, authUserId, admin));
        return pagos.stream().map(this::toPagoResponse).toList();
    }

    @Transactional
    public PagoResponse actualizar(Long id, @Valid ActualizarPagoRequest request) {
        Pago pago = pagoRepository.findById(id)
                .orElseThrow(() -> new PagoNotFoundException("Pago no encontrado"));
        SolicitudResponse solicitud = validarSolicitud(request.getSolicitudId(), request.getClienteId(), request.getTecnicoId(), false);
        aplicarDatosBasicos(pago, request.getSolicitudId(), request.getClienteId(), request.getTecnicoId(),
                request.getMonto(), request.getMetodo());
        pago.setClienteAuthUserId(solicitud.getClienteAuthUserId());
        pago.setUpdatedAt(Instant.now());
        return toPagoResponse(pagoRepository.save(pago));
    }

    @Transactional
    public PagoResponse actualizarEstado(Long id, @Valid ActualizarEstadoPagoRequest request) {
        Pago pago = pagoRepository.findById(id)
                .orElseThrow(() -> new PagoNotFoundException("Pago no encontrado"));
        String nuevo = request.getEstado().trim().toUpperCase();
        if (!TRANSICIONES.getOrDefault(pago.getEstado(), Set.of()).contains(nuevo)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Transicion de pago no permitida: " + pago.getEstado() + " -> " + nuevo);
        }
        pago.setEstado(nuevo);
        pago.setUpdatedAt(Instant.now());
        if ("LIQUIDADO".equals(nuevo)) {
            pago.setLiquidadoAt(Instant.now());
        }
        return toPagoResponse(pagoRepository.save(pago));
    }

    @Transactional
    public PagoResponse confirmarServicio(Long id, Long authUserId, boolean admin) {
        Pago pago = pagoRepository.findById(id)
                .orElseThrow(() -> new PagoNotFoundException("Pago no encontrado"));
        enforceOwnership(pago, authUserId, admin);
        if (Set.of("DESEMBOLSO_PENDIENTE", "DESEMBOLSO_EN_REVISION", "LIQUIDADO").contains(pago.getEstado())) {
            return toPagoResponse(pago);
        }
        if (!"RETENIDO".equals(pago.getEstado())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Este pago no esta pendiente de confirmacion del cliente");
        }

        SolicitudResponse solicitud = validarSolicitud(
                pago.getSolicitudId(), pago.getClienteId(), pago.getTecnicoId(), false);
        if (!Set.of("ASIGNADA", "EN_CAMINO", "EN_PROCESO", "FINALIZADA")
                .contains(solicitud.getEstado().toUpperCase())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "La solicitud no esta en una etapa que permita confirmar el servicio");
        }

        if (!"FINALIZADA".equalsIgnoreCase(solicitud.getEstado())) {
            msServiceRequestClient.actualizarEstado(pago.getSolicitudId(), Map.of(
                    "estado", "FINALIZADA",
                    "tecnicoId", pago.getTecnicoId(),
                    "motivo", "Trabajo confirmado por el cliente; desembolso pendiente de verificacion"
            ));
        }
        if (pago.getTecnicoAuthUserId() == null) {
            pago.setTecnicoAuthUserId(resolverTecnicoAuthUserId(pago.getTecnicoId()));
        }
        pago.setTrabajadorAuthUserId(null);
        pago.setEstado("DESEMBOLSO_PENDIENTE");
        pago.setClienteConfirmoAt(Instant.now());
        pago.setUpdatedAt(Instant.now());
        Pago saved = pagoRepository.save(pago);
        enviarNotificacionConfirmacion(saved);
        notificarTrabajadoresDisponibles(saved);
        return toPagoResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<PagoResponse> listarPagosTecnico(Long authUserId) {
        return pagoRepository.findByTecnicoAuthUserIdOrderByCreatedAtDesc(authUserId).stream()
                .map(this::toPagoResponse).toList();
    }

    @Transactional(readOnly = true)
    public List<PagoResponse> listarDesembolsos(Long authUserId, boolean admin) {
        return pagoRepository.findByEstadoInOrderByClienteConfirmoAtAsc(
                        Set.of("DESEMBOLSO_PENDIENTE", "DESEMBOLSO_EN_REVISION")).stream()
                .filter(p -> admin || "DESEMBOLSO_PENDIENTE".equals(p.getEstado())
                        || authUserId.equals(p.getTrabajadorAuthUserId()))
                .map(this::toDesembolsoResponse).toList();
    }

    @Transactional
    public PagoResponse asignarDesembolso(Long pagoId, Long trabajadorAuthUserId, boolean admin) {
        Pago pago = pagoRepository.findById(pagoId)
                .orElseThrow(() -> new PagoNotFoundException("Pago no encontrado"));
        if ("DESEMBOLSO_EN_REVISION".equals(pago.getEstado())
                && trabajadorAuthUserId.equals(pago.getTrabajadorAuthUserId())) return toPagoResponse(pago);
        if (!"DESEMBOLSO_PENDIENTE".equals(pago.getEstado())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "El desembolso ya fue tomado o procesado");
        }
        pago.setTrabajadorAuthUserId(trabajadorAuthUserId);
        pago.setEstado("DESEMBOLSO_EN_REVISION");
        pago.setUpdatedAt(Instant.now());
        Pago saved = pagoRepository.save(pago);
        notificar(trabajadorAuthUserId, "Desembolso asignado",
                "Debes verificar y pagar la solicitud " + pago.getSolicitudId() + ".");
        return toPagoResponse(saved);
    }

    @Transactional
    public PagoResponse registrarDesembolso(Long pagoId, Long trabajadorAuthUserId, boolean admin,
                                             String numeroOperacion, String observacion) {
        Pago pago = pagoRepository.findById(pagoId)
                .orElseThrow(() -> new PagoNotFoundException("Pago no encontrado"));
        if (!"DESEMBOLSO_EN_REVISION".equals(pago.getEstado())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "El desembolso no esta en revision");
        }
        if (!admin && !trabajadorAuthUserId.equals(pago.getTrabajadorAuthUserId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "El desembolso esta asignado a otro trabajador");
        }
        CuentaDesembolso cuenta = cuentaDesembolsoRepository.findByTecnicoId(pago.getTecnicoId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.CONFLICT,
                        "El tecnico aun no registro una cuenta de desembolso"));
        if (!"ACTIVA".equals(cuenta.getEstado())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "La cuenta de desembolso no esta activa");
        }
        String operacion = numeroOperacion == null || numeroOperacion.isBlank()
                ? String.format("SVY-DES-%08d-%d", pago.getId(), Instant.now().toEpochMilli())
                : numeroOperacion.trim();
        pago.setNumeroOperacionDesembolso(operacion);
        pago.setComprobanteDesembolsoCodigo(String.format("DES-%08d", pago.getId()));
        pago.setObservacionDesembolso(limpiar(observacion));
        pago.setEstado("LIQUIDADO");
        pago.setLiquidadoAt(Instant.now());
        pago.setUpdatedAt(Instant.now());
        Pago saved = pagoRepository.save(pago);
        notificar(pago.getTecnicoAuthUserId(), "Pago depositado",
                "Se deposito S/ " + pago.getNeto() + " por la solicitud " + pago.getSolicitudId()
                        + ". Comprobante: " + pago.getComprobanteDesembolsoCodigo()
                        + ". Operacion: " + pago.getNumeroOperacionDesembolso());
        notificar(pago.getClienteAuthUserId(), "Pago entregado al tecnico",
                "El desembolso de la solicitud " + pago.getSolicitudId() + " fue verificado.");
        return toPagoResponse(saved);
    }

    @Transactional(readOnly = true)
    public ComprobanteDesembolsoResponse obtenerComprobanteDesembolso(Long pagoId, Long authUserId, boolean admin, boolean trabajador) {
        Pago pago = pagoRepository.findById(pagoId)
                .orElseThrow(() -> new PagoNotFoundException("Pago no encontrado"));
        boolean permitido = admin || (trabajador && authUserId.equals(pago.getTrabajadorAuthUserId()))
                || authUserId.equals(pago.getTecnicoAuthUserId()) || authUserId.equals(pago.getClienteAuthUserId());
        if (!permitido) throw new ResponseStatusException(HttpStatus.FORBIDDEN, "No tienes acceso al comprobante");
        if (pago.getComprobanteDesembolsoCodigo() == null || !"LIQUIDADO".equals(pago.getEstado())) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Comprobante de desembolso no encontrado");
        }
        CuentaDesembolso cuenta = cuentaDesembolsoRepository.findByTecnicoId(pago.getTecnicoId()).orElse(null);
        return ComprobanteDesembolsoResponse.builder()
                .codigo(pago.getComprobanteDesembolsoCodigo()).pagoId(pago.getId())
                .solicitudId(pago.getSolicitudId()).tecnicoId(pago.getTecnicoId())
                .tecnicoNombre(resolverTecnicoNombre(pago.getTecnicoId()))
                .metodoDestino(cuenta == null ? null : cuenta.getMetodo())
                .destino(destinoCuenta(cuenta)).titular(cuenta == null ? null : cuenta.getTitular())
                .monto(pago.getNeto()).moneda(pago.getMoneda())
                .numeroOperacion(pago.getNumeroOperacionDesembolso())
                .trabajadorAuthUserId(pago.getTrabajadorAuthUserId())
                .observacion(pago.getObservacionDesembolso()).emitidoAt(pago.getLiquidadoAt()).build();
    }

    @Transactional
    public void eliminar(Long id) {
        if (!pagoRepository.existsById(id)) {
            throw new PagoNotFoundException("Pago no encontrado");
        }
        pagoRepository.deleteById(id);
    }

    private SolicitudResponse validarConsistenciaSolicitud(CrearPagoRequest request, TipoPago tipo) {
        return validarSolicitud(request.getSolicitudId(), request.getClienteId(), request.getTecnicoId(), tipo == TipoPago.VISITA);
    }

    private SolicitudResponse validarSolicitud(Long solicitudId, Long clienteId, Long tecnicoId, boolean permitirSinTecnico) {
        SolicitudResponse solicitud;
        try {
            solicitud = msServiceRequestClient.obtenerSolicitud(solicitudId);
        } catch (ResponseStatusException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "No se pudo validar la solicitud en MS4");
        }
        if (solicitud == null || solicitud.getId() == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Solicitud no encontrada");
        }
        if (!clienteId.equals(solicitud.getClienteId())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Cliente no coincide con la solicitud");
        }
        if (!permitirSinTecnico && (solicitud.getTecnicoAsignadoId() == null
                || tecnicoId == null || !tecnicoId.equals(solicitud.getTecnicoAsignadoId()))) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Tecnico no coincide con la asignacion de la solicitud");
        }
        return solicitud;
    }

    private Cotizacion validarCotizacion(CrearPagoRequest request, TipoPago tipo, SolicitudResponse solicitud) {
        if (request.getCotizacionId() == null && !Boolean.TRUE.equals(solicitud.getRequiereCotizacion())
                && tipo == TipoPago.TOTAL) {
            return null;
        }
        if (request.getCotizacionId() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La cotizacion es obligatoria");
        }
        Cotizacion cotizacion = cotizacionRepository.findById(request.getCotizacionId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Cotizacion no encontrada"));
        if (!request.getSolicitudId().equals(cotizacion.getSolicitudId())
                || !request.getClienteId().equals(cotizacion.getClienteId())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "La cotizacion no corresponde a la solicitud y cliente");
        }
        if (cotizacion.getEstado() != EstadoCotizacion.ACEPTADA) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "La cotizacion debe estar aceptada");
        }
        if (tipo == TipoPago.VISITA && !Boolean.TRUE.equals(cotizacion.getRequiereVisita())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "La cotizacion no requiere visita tecnica");
        }
        return cotizacion;
    }

    private BigDecimal montoSeguro(
            CrearPagoRequest request, Cotizacion cotizacion, SolicitudResponse solicitud, TipoPago tipo) {
        if (cotizacion == null) {
            if (solicitud.getPrecioEstimado() == null || solicitud.getPrecioEstimado().signum() <= 0) {
                throw new ResponseStatusException(HttpStatus.CONFLICT,
                        "El servicio no tiene un precio fijo configurado; requiere cotizacion");
            }
            return solicitud.getPrecioEstimado();
        }
        if (tipo == TipoPago.VISITA) {
            if (cotizacion.getTarifaVisita().signum() <= 0) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "La tarifa de visita no esta configurada");
            }
            return cotizacion.getTarifaVisita();
        }
        if (tipo == TipoPago.TOTAL) {
            return cotizacion.getTotal();
        }
        if (request.getMonto() == null || request.getMonto().signum() <= 0
                || request.getMonto().compareTo(cotizacion.getTotal()) > 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El monto parcial no es valido");
        }
        return request.getMonto();
    }

    private void validarEstadoSolicitudParaPago(SolicitudResponse solicitud, TipoPago tipo) {
        if (tipo == TipoPago.VISITA) {
            return;
        }
        if (solicitud.getTecnicoAsignadoId() == null) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Primero debe existir un tecnico asignado");
        }
        if (!Set.of("ASIGNADA", "EN_CAMINO", "EN_PROCESO")
                .contains(solicitud.getEstado().toUpperCase())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "El pago anticipado se habilita cuando el tecnico acepta la asignacion");
        }
    }

    private void validarPagoDuplicado(Long solicitudId, TipoPago tipo) {
        if (tipo == TipoPago.VISITA) {
            return;
        }
        if (pagoRepository.existsBySolicitudIdAndTipoPagoAndEstadoIn(
                solicitudId, tipo.name(), Set.of("RETENIDO", "DESEMBOLSO_PENDIENTE",
                        "DESEMBOLSO_EN_REVISION", "LIQUIDADO", "CAPTURADO"))) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "La solicitud ya tiene un pago activo de este tipo");
        }
    }

    private void validarDatosCheckout(CrearPagoRequest request) {
        String metodo = request.getMetodo().trim().toUpperCase();
        if (!Set.of("YAPE_SIMULADO", "TARJETA_SIMULADA", "TRANSFERENCIA_SIMULADA").contains(metodo)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Metodo de pago no permitido");
        }
        if (request.getReferenciaMetodo() == null || request.getReferenciaMetodo().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La referencia de la operacion es obligatoria");
        }

        String tipo = request.getTipoComprobante().trim().toUpperCase();
        String documento = request.getNumeroDocumento().replaceAll("\\D", "");
        if (!Set.of("BOLETA", "FACTURA").contains(tipo)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Tipo de comprobante no permitido");
        }
        if ("BOLETA".equals(tipo) && documento.length() != 8) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La boleta requiere un DNI de 8 digitos");
        }
        if ("FACTURA".equals(tipo) && documento.length() != 11) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La factura requiere un RUC de 11 digitos");
        }
        if ("FACTURA".equals(tipo)
                && (request.getDireccionReceptor() == null || request.getDireccionReceptor().isBlank())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La direccion fiscal es obligatoria para factura");
        }
    }

    private void crearComprobante(Pago pago, CrearPagoRequest request) {
        if (comprobantePagoRepository.findByPagoId(pago.getId()).isPresent()) {
            return;
        }
        String tipo = request.getTipoComprobante().trim().toUpperCase();
        ComprobantePago comprobante = ComprobantePago.builder()
                .pagoId(pago.getId())
                .tipo(tipo)
                .serie("FACTURA".equals(tipo) ? "F001" : "B001")
                .numero(String.format("%08d", pago.getId()))
                .tipoDocumento(request.getTipoDocumento().trim().toUpperCase())
                .numeroDocumento(request.getNumeroDocumento().replaceAll("\\D", ""))
                .nombreReceptor(request.getNombreReceptor().trim())
                .direccionReceptor(limpiar(request.getDireccionReceptor()))
                .emailReceptor(limpiar(request.getEmailReceptor()))
                .moneda(pago.getMoneda())
                .total(pago.getMonto())
                .estado("GENERADO")
                .emitidoAt(Instant.now())
                .build();
        comprobantePagoRepository.save(comprobante);
    }

    private ComprobantePagoResponse toComprobanteResponse(ComprobantePago comprobante) {
        return ComprobantePagoResponse.builder()
                .id(comprobante.getId())
                .pagoId(comprobante.getPagoId())
                .tipo(comprobante.getTipo())
                .serie(comprobante.getSerie())
                .numero(comprobante.getNumero())
                .tipoDocumento(comprobante.getTipoDocumento())
                .numeroDocumento(comprobante.getNumeroDocumento())
                .nombreReceptor(comprobante.getNombreReceptor())
                .direccionReceptor(comprobante.getDireccionReceptor())
                .emailReceptor(comprobante.getEmailReceptor())
                .moneda(comprobante.getMoneda())
                .total(comprobante.getTotal())
                .estado(comprobante.getEstado())
                .emitidoAt(comprobante.getEmitidoAt())
                .build();
    }

    private PagoResponse toPagoResponse(Pago pago) {
        PagoResponse response = pagoMapper.toResponse(pago);
        response.setComprobanteDisponible(
                pago.getId() != null && comprobantePagoRepository.existsByPagoId(pago.getId()));
        return response;
    }

    private PagoResponse toDesembolsoResponse(Pago pago) {
        PagoResponse response = toPagoResponse(pago);
        response.setTecnicoNombre(resolverTecnicoNombre(pago.getTecnicoId()));
        cuentaDesembolsoRepository.findByTecnicoId(pago.getTecnicoId())
                .ifPresent(cuenta -> response.setCuentaDesembolso(CuentaDesembolsoResponse.builder()
                        .id(cuenta.getId()).tecnicoId(cuenta.getTecnicoId()).metodo(cuenta.getMetodo())
                        .titular(cuenta.getTitular()).tipoDocumento(cuenta.getTipoDocumento())
                        .numeroDocumento(cuenta.getNumeroDocumento()).telefonoYape(cuenta.getTelefonoYape())
                        .banco(cuenta.getBanco()).numeroCuenta(cuenta.getNumeroCuenta()).cci(cuenta.getCci())
                        .estado(cuenta.getEstado()).updatedAt(cuenta.getUpdatedAt()).build()));
        return response;
    }

    private String resolverTecnicoNombre(Long tecnicoId) {
        try {
            return msAssignmentClient.obtenerTecnico(tecnicoId).getNombre();
        } catch (Exception ignored) {
            return "Tecnico #" + tecnicoId;
        }
    }

    private String destinoCuenta(CuentaDesembolso cuenta) {
        if (cuenta == null) return null;
        if ("YAPE".equals(cuenta.getMetodo())) return ocultar(cuenta.getTelefonoYape(), 3);
        return cuenta.getBanco() + " - " + ocultar(cuenta.getNumeroCuenta(), 4);
    }

    private String ocultar(String valor, int visibles) {
        if (valor == null || valor.length() <= visibles) return valor;
        return "*".repeat(valor.length() - visibles) + valor.substring(valor.length() - visibles);
    }

    private String limpiar(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private void aplicarMontos(Pago pago, BigDecimal montoRequest, TipoPago tipo) {
        BigDecimal monto = montoRequest.setScale(2, RoundingMode.HALF_UP);
        BigDecimal comision = tipo == TipoPago.VISITA
                ? monto
                : monto.multiply(comisionPorcentaje).setScale(2, RoundingMode.HALF_UP);
        pago.setMonto(monto);
        pago.setComision(comision);
        pago.setNeto(monto.subtract(comision).setScale(2, RoundingMode.HALF_UP));
    }

    private void aplicarDatosBasicos(Pago pago, Long solicitudId, Long clienteId, Long tecnicoId,
                                     BigDecimal montoRequest, String metodo) {
        pago.setSolicitudId(solicitudId);
        pago.setClienteId(clienteId);
        pago.setTecnicoId(tecnicoId);
        pago.setMetodo(metodo.trim().toUpperCase());
        aplicarMontos(pago, montoRequest, TipoPago.valueOf(pago.getTipoPago()));
    }

    private void enforceOwnership(Pago pago, Long authUserId, boolean admin) {
        if (!admin && (authUserId == null || pago.getClienteAuthUserId() == null
                || !authUserId.equals(pago.getClienteAuthUserId()))) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "No tienes acceso a este pago");
        }
    }

    private void enviarNotificacionPago(Pago pago) {
        try {
            msNotificationClient.crearNotificacion(Map.of(
                    "authUserId", pago.getClienteAuthUserId(),
                    "destinatario", "auth-user-" + pago.getClienteAuthUserId(),
                    "canal", "APP",
                    "titulo", "Pago registrado",
                    "mensaje", "Se registro el pago de la solicitud " + pago.getSolicitudId()
            ));
        } catch (Exception ignored) {
            // El registro financiero no se revierte por una falla temporal de notificaciones.
        }
    }

    private void enviarNotificacionConfirmacion(Pago pago) {
        notificar(pago.getClienteAuthUserId(), "Trabajo confirmado",
                "Confirmaste la solicitud " + pago.getSolicitudId()
                        + ". Un trabajador verificara el desembolso.");
        notificar(pago.getTecnicoAuthUserId(), "Cliente confirmo el trabajo",
                "La solicitud " + pago.getSolicitudId()
                        + " fue completada. Tu pago esta pendiente de verificacion.");
    }

    private Long resolverTecnicoAuthUserId(Long tecnicoId) {
        if (tecnicoId == null) return null;
        try {
            var tecnico = msAssignmentClient.obtenerTecnico(tecnicoId);
            if (tecnico.getAuthUserId() == null || !Boolean.TRUE.equals(tecnico.getActivo())) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "El tecnico no tiene una cuenta activa");
            }
            return tecnico.getAuthUserId();
        } catch (ResponseStatusException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,
                    "No se pudo resolver la cuenta autenticada del tecnico");
        }
    }

    private void notificarTrabajadoresDisponibles(Pago pago) {
        try {
            for (Map<String, Object> trabajador : msAuthClient.listarTrabajadoresActivos()) {
                Object id = trabajador.get("authUserId");
                if (id != null) notificar(Long.valueOf(id.toString()), "Nuevo desembolso pendiente",
                        "El cliente confirmo la solicitud " + pago.getSolicitudId()
                                + ". Toma el caso desde la cola de desembolsos para procesarlo.");
            }
        } catch (Exception ignored) {
            // La cola permanece disponible aunque Auth o Notificaciones no respondan temporalmente.
        }
    }

    private String guardarComprobante(Long pagoId, MultipartFile archivo) {
        if (archivo == null || archivo.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Adjunta el comprobante del desembolso");
        }
        if (archivo.getSize() > 10L * 1024L * 1024L) {
            throw new ResponseStatusException(HttpStatus.PAYLOAD_TOO_LARGE, "El comprobante no debe superar 10 MB");
        }
        String contentType = archivo.getContentType();
        if (contentType == null || !Set.of("application/pdf", "image/jpeg", "image/png", "image/webp").contains(contentType)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Adjunta un PDF, JPG, PNG o WEBP");
        }
        String original = archivo.getOriginalFilename() == null ? "comprobante" : archivo.getOriginalFilename();
        String safe = original.replaceAll("[^a-zA-Z0-9._-]", "_");
        Path dir = Path.of(uploadDir).toAbsolutePath().normalize();
        Path target = dir.resolve("pago-" + pagoId + "-" + UUID.randomUUID() + "-" + safe).normalize();
        if (!target.startsWith(dir)) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Nombre de archivo invalido");
        try {
            Files.createDirectories(dir);
            Files.copy(archivo.getInputStream(), target, StandardCopyOption.REPLACE_EXISTING);
            return target.toString();
        } catch (IOException ex) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "No se pudo guardar el comprobante");
        }
    }

    private void notificar(Long authUserId, String titulo, String mensaje) {
        if (authUserId == null) return;
        try {
            msNotificationClient.crearNotificacion(Map.of(
                    "authUserId", authUserId,
                    "destinatario", "auth-user-" + authUserId,
                    "canal", "APP",
                    "titulo", titulo,
                    "mensaje", mensaje));
        } catch (Exception ignored) {
            // El movimiento financiero no se revierte por una falla temporal de notificaciones.
        }
    }

}
