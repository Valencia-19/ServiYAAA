package com.upeu.assignment.service;

import com.upeu.assignment.client.MsReviewClient;
import com.upeu.assignment.client.MsServiceRequestClient;
import com.upeu.assignment.client.MsTechnicianClient;
import com.upeu.assignment.client.MsPaymentClient;
import com.upeu.assignment.dto.ActualizarEstadoSolicitudRequest;
import com.upeu.assignment.dto.AsignacionResponse;
import com.upeu.assignment.dto.CandidatoDto;
import com.upeu.assignment.dto.CandidatoPageResponse;
import com.upeu.assignment.dto.TecnicoCercanoDto;
import com.upeu.assignment.dto.TecnicoResponse;
import com.upeu.assignment.entity.Asignacion;
import com.upeu.assignment.entity.AsignacionBusqueda;
import com.upeu.assignment.entity.AsignacionCandidato;
import com.upeu.assignment.entity.AsignacionOferta;
import com.upeu.assignment.entity.ConfigRegla;
import com.upeu.assignment.exception.AsignacionNoDisponibleException;
import com.upeu.assignment.mapper.AsignacionMapper;
import com.upeu.assignment.repository.AsignacionBusquedaRepository;
import com.upeu.assignment.repository.AsignacionCandidatoRepository;
import com.upeu.assignment.repository.AsignacionOfertaRepository;
import com.upeu.assignment.repository.AsignacionRepository;
import com.upeu.assignment.repository.ConfigReglaRepository;
import com.upeu.assignment.repository.TecnicoReporteRepository;
import com.upeu.assignment.repository.CotizacionEvaluacionRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cloud.client.circuitbreaker.CircuitBreaker;
import org.springframework.cloud.client.circuitbreaker.CircuitBreakerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class AsignacionService {

    private final AsignacionRepository asignacionRepository;
    private final ConfigReglaRepository configReglaRepository;
    private final AsignacionBusquedaRepository busquedaRepository;
    private final AsignacionCandidatoRepository candidatoRepository;
    private final AsignacionOfertaRepository ofertaRepository;

    private final MsTechnicianClient msTechnicianClient;
    private final MsServiceRequestClient msServiceRequestClient;
    private final MsReviewClient msReviewClient;
    private final MsPaymentClient msPaymentClient;

    private final CircuitBreakerFactory<?, ?> circuitBreakerFactory;
    private final AsignacionMapper asignacionMapper;
    private final TecnicoReporteRepository tecnicoReporteRepository;
    private final CotizacionEvaluacionRepository cotizacionEvaluacionRepository;

    @Transactional(readOnly = true)
    public List<CandidatoDto> obtenerCotizadores(Long solicitudId) {
        com.upeu.assignment.dto.SolicitudResponse solicitud = validarSolicitudParaEvaluacion(solicitudId);
        ConfigRegla regla = configReglaRepository.findFirstByActivoTrue().orElseGet(this::reglaPorDefecto);
        Map<Long, TecnicoResponse> detalles = obtenerDetallesTecnicos();
        return obtenerTecnicosCercanos(solicitudId, regla.getRadioMaximoKm()).stream()
                .filter(tecnico -> obtenerEspecialidades(tecnico.getTecnicoId()).stream()
                        .anyMatch(especialidad -> Boolean.TRUE.equals(especialidad.getActivo())
                                && solicitud.getCategoriaCodigo().equalsIgnoreCase(especialidad.getCategoriaCodigo())))
                .map(tecnico -> {
                    TecnicoResponse detalle = detalles.get(tecnico.getTecnicoId());
                    Double reputacion = obtenerPromedioRanking(tecnico.getTecnicoId());
                    List<String> especialidades = obtenerEspecialidades(tecnico.getTecnicoId()).stream()
                            .filter(item -> Boolean.TRUE.equals(item.getActivo()))
                            .map(item -> item.getServicioCodigo() == null ? item.getCategoriaCodigo() : item.getServicioCodigo())
                            .distinct().toList();
                    Double ranking = reputacion != null ? reputacion : tecnico.getRanking() != null ? tecnico.getRanking() : 0.0;
                    return CandidatoDto.builder()
                            .tecnicoId(tecnico.getTecnicoId())
                            .nombre(detalle == null ? "Tecnico" : detalle.getNombre())
                            .descripcion(detalle == null ? null : detalle.getDescripcion())
                            .distanciaKm(tecnico.getDistanciaKm())
                            .ranking(ranking)
                            .scoreTotal(ranking * 10)
                            .especialidades(especialidades)
                            .precioDesde(precioMinimo(tecnico.getTecnicoId()))
                            .tarifaVisita(tarifaVisitaMinima(tecnico.getTecnicoId()))
                            .estado("DISPONIBLE")
                            .build();
                })
                .sorted(Comparator.comparing(CandidatoDto::getDistanciaKm, Comparator.nullsLast(Double::compareTo)))
                .limit(regla.getMaxCandidatos())
                .toList();
    }

    @Transactional
    public com.upeu.assignment.dto.CotizacionEvaluacionResponse enviarEvaluacion(
            Long solicitudId, Long tecnicoId, String tipo
    ) {
        validarSolicitudParaEvaluacion(solicitudId);
        String tipoNormalizado = tipo == null ? "VIRTUAL" : tipo.trim().toUpperCase();
        if (!List.of("VIRTUAL", "PRESENCIAL").contains(tipoNormalizado)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Tipo de evaluacion no permitido");
        }
        boolean candidato = obtenerCotizadores(solicitudId).stream()
                .anyMatch(item -> tecnicoId.equals(item.getTecnicoId()));
        if (!candidato) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El tecnico no es compatible con la solicitud");
        }
        if (cotizacionEvaluacionRepository.existsBySolicitudIdAndEstado(solicitudId, "ENVIADA")) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Ya existe una evaluacion pendiente de respuesta");
        }
        return evaluacionResponse(cotizacionEvaluacionRepository.save(
                com.upeu.assignment.entity.CotizacionEvaluacion.builder()
                        .solicitudId(solicitudId).tecnicoId(tecnicoId).tipo(tipoNormalizado)
                        .estado("ENVIADA").enviadaAt(Instant.now()).build()));
    }

    @Transactional(readOnly = true)
    public List<com.upeu.assignment.dto.CotizacionEvaluacionResponse> listarEvaluacionesSolicitud(Long solicitudId) {
        validarSolicitudParaEvaluacion(solicitudId);
        return cotizacionEvaluacionRepository.findBySolicitudIdOrderByEnviadaAtDesc(solicitudId).stream()
                .map(this::evaluacionResponse).toList();
    }

    @Transactional(readOnly = true)
    public List<com.upeu.assignment.dto.CotizacionEvaluacionResponse> listarEvaluacionesTecnico(Long tecnicoId) {
        enforceTecnicoOwnership(tecnicoId);
        return cotizacionEvaluacionRepository.findByTecnicoIdOrderByEnviadaAtDesc(tecnicoId).stream()
                .map(this::evaluacionResponse).toList();
    }

    @Transactional
    public com.upeu.assignment.dto.CotizacionEvaluacionResponse responderEvaluacion(Long id, boolean aceptar) {
        com.upeu.assignment.entity.CotizacionEvaluacion evaluacion = cotizacionEvaluacionRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Evaluacion no encontrada"));
        enforceTecnicoOwnership(evaluacion.getTecnicoId());
        if (!"ENVIADA".equals(evaluacion.getEstado())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "La evaluacion ya fue respondida");
        }
        evaluacion.setEstado(aceptar ? "ACEPTADA" : "RECHAZADA");
        evaluacion.setRespondidaAt(Instant.now());
        cotizacionEvaluacionRepository.save(evaluacion);
        if (aceptar) {
            actualizarEstadoSolicitud(evaluacion.getSolicitudId(),
                    "PRESENCIAL".equals(evaluacion.getTipo()) ? "VISITA_REQUERIDA" : "PENDIENTE_COTIZACION", null);
        }
        return evaluacionResponse(evaluacion);
    }

    private com.upeu.assignment.dto.SolicitudResponse validarSolicitudParaEvaluacion(Long solicitudId) {
        if (!hasAuthority("ADMIN") && !hasAuthority("TRABAJADOR")) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Se requiere el rol TRABAJADOR");
        }
        com.upeu.assignment.dto.SolicitudResponse solicitud = obtenerSolicitudCompleta(solicitudId);
        if (!Boolean.TRUE.equals(solicitud.getRequiereCotizacion())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "La solicitud no requiere cotizacion");
        }
        if (!List.of("EN_REVISION", "VISITA_REQUERIDA", "PENDIENTE_COTIZACION").contains(solicitud.getEstado())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "La solicitud no esta disponible para evaluacion");
        }
        return solicitud;
    }

    private com.upeu.assignment.dto.CotizacionEvaluacionResponse evaluacionResponse(
            com.upeu.assignment.entity.CotizacionEvaluacion evaluacion
    ) {
        return com.upeu.assignment.dto.CotizacionEvaluacionResponse.builder()
                .id(evaluacion.getId()).solicitudId(evaluacion.getSolicitudId())
                .tecnicoId(evaluacion.getTecnicoId()).tipo(evaluacion.getTipo())
                .estado(evaluacion.getEstado()).enviadaAt(evaluacion.getEnviadaAt())
                .respondidaAt(evaluacion.getRespondidaAt()).build();
    }

    @Transactional
    public Map<String, Object> reportarTecnico(Long solicitudId, Long tecnicoId, String motivo) {
        if (!hasAuthority("CLIENTE")) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Se requiere el rol CLIENTE");
        }
        com.upeu.assignment.dto.SolicitudResponse solicitud = obtenerSolicitudCompleta(solicitudId);
        Long authUserId = currentAuthUserId();
        if (authUserId == null || !authUserId.equals(solicitud.getClienteAuthUserId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "No puedes reportar un servicio de otro cliente");
        }
        if (solicitud.getTecnicoAsignadoId() == null || !tecnicoId.equals(solicitud.getTecnicoAsignadoId())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "El tecnico no esta asignado a esta solicitud");
        }
        com.upeu.assignment.entity.TecnicoReporte reporte = tecnicoReporteRepository.save(
                com.upeu.assignment.entity.TecnicoReporte.builder()
                        .solicitudId(solicitudId)
                        .tecnicoId(tecnicoId)
                        .clienteAuthUserId(authUserId)
                        .motivo(motivo.trim())
                        .estado("ABIERTO")
                        .createdAt(Instant.now())
                        .build());
        return reporteResponse(reporte);
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> listarReportes() {
        return tecnicoReporteRepository.findAllByOrderByCreatedAtDesc().stream()
                .map(this::reporteResponse)
                .toList();
    }

    private Map<String, Object> reporteResponse(com.upeu.assignment.entity.TecnicoReporte reporte) {
        Map<String, Object> response = new java.util.LinkedHashMap<>();
        response.put("id", reporte.getId());
        response.put("solicitudId", reporte.getSolicitudId());
        response.put("tecnicoId", reporte.getTecnicoId());
        response.put("clienteAuthUserId", reporte.getClienteAuthUserId());
        response.put("motivo", reporte.getMotivo());
        response.put("estado", reporte.getEstado());
        response.put("createdAt", reporte.getCreatedAt());
        return response;
    }

    @Transactional
    public List<CandidatoDto> obtenerCandidatos(Long solicitudId) {
        // Si ya hay una asignaciÃ³n, lanzar excepciÃ³n o retornar vacÃ­o
        if (asignacionRepository.findBySolicitudId(solicitudId).isPresent()) {
            throw new IllegalStateException("La solicitud ya tiene una asignacion");
        }

        com.upeu.assignment.dto.SolicitudResponse solicitud = validarSolicitudAsignable(solicitudId);

        ConfigRegla regla = configReglaRepository.findFirstByActivoTrue()
                .orElseGet(this::reglaPorDefecto);
        String catCodigo = (solicitud != null && solicitud.getCategoriaCodigo() != null) 
                                ? solicitud.getCategoriaCodigo() 
                                : (regla.getCategoriaCodigo() != null ? regla.getCategoriaCodigo() : "GENERAL");
        String servCodigo = (solicitud != null && solicitud.getServicioCodigo() != null) 
                                ? solicitud.getServicioCodigo() 
                                : "MANUAL";
        Double lat = (solicitud != null && solicitud.getLat() != null) ? solicitud.getLat() : 0.0;
        Double lng = (solicitud != null && solicitud.getLng() != null) ? solicitud.getLng() : 0.0;

        // 1. Iniciar BÃºsqueda
        AsignacionBusqueda busqueda = AsignacionBusqueda.builder()
                .solicitudId(solicitudId)
                .categoriaCodigo(catCodigo)
                .servicioCodigo(servCodigo)
                .lat(lat) 
                .lng(lng) 
                .radioActualKm(regla.getRadioInicialKm())
                .intentos(1)
                .totalCandidatos(0)
                .startedAt(Instant.now())
                .build();
        busqueda = busquedaRepository.save(busqueda);

        // 2. Obtener TÃ©cnicos Cercanos (MS3)
        List<TecnicoCercanoDto> tecnicos = obtenerTecnicosCercanos(solicitudId, regla.getRadioMaximoKm());
        
        if (tecnicos == null || tecnicos.isEmpty()) {
            return List.of();
        }

        // 3. Evaluar Ranking (MS7) y Guardar Candidatos
        AsignacionBusqueda finalBusqueda = busqueda;
        List<AsignacionCandidato> candidatos = tecnicos.stream()
                .map(t -> evaluarCandidato(t, finalBusqueda, solicitud))
                .filter(Optional::isPresent)
                .map(Optional::get)
                .sorted(Comparator.comparing(AsignacionCandidato::getScoreTotal).reversed())
                .limit(regla.getMaxCandidatos())
                .collect(Collectors.toList());

        if (!candidatos.isEmpty()) {
            candidatoRepository.saveAll(candidatos);
            busqueda.setTotalCandidatos(candidatos.size());
            busqueda.setFinishedAt(Instant.now());
            busquedaRepository.save(busqueda);
        }

        Map<Long, TecnicoResponse> detalles = obtenerDetallesTecnicos();
        return candidatos.stream()
                .map(c -> toCandidatoDto(c, detalles.get(c.getTecnicoId())))
                .collect(Collectors.toList());
    }

    @Transactional
    public CandidatoPageResponse buscarCandidatosCliente(
            Long solicitudId, int page, int size, Double distanciaMaxKm, Double rankingMinimo, String texto
    ) {
        if (!hasAuthority("CLIENTE") && !hasAuthority("ADMIN")) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Se requiere el rol CLIENTE");
        }
        int safePage = Math.max(0, page);
        int safeSize = Math.min(20, Math.max(1, size));
        String query = texto == null ? "" : texto.trim().toLowerCase();
        List<CandidatoDto> filtrados = obtenerCandidatos(solicitudId).stream()
                .filter(c -> distanciaMaxKm == null || c.getDistanciaKm() == null || c.getDistanciaKm() <= distanciaMaxKm)
                .filter(c -> rankingMinimo == null || c.getRanking() == null || c.getRanking() >= rankingMinimo)
                .filter(c -> query.isBlank() || contains(c.getNombre(), query) || contains(c.getDescripcion(), query)
                        || c.getEspecialidades().stream().anyMatch(value -> contains(value, query)))
                .sorted(Comparator.comparing(CandidatoDto::getDistanciaKm, Comparator.nullsLast(Double::compareTo))
                        .thenComparing(CandidatoDto::getRanking, Comparator.nullsLast(Comparator.reverseOrder())))
                .toList();
        int from = Math.min(safePage * safeSize, filtrados.size());
        int to = Math.min(from + safeSize, filtrados.size());
        return CandidatoPageResponse.builder()
                .content(filtrados.subList(from, to))
                .page(safePage)
                .size(safeSize)
                .totalElements(filtrados.size())
                .totalPages((int) Math.ceil(filtrados.size() / (double) safeSize))
                .build();
    }

    @Transactional
    public com.upeu.assignment.dto.AsignacionOfertaResponse seleccionarTecnicoCliente(Long solicitudId, Long tecnicoId) {
        if (!hasAuthority("CLIENTE") && !hasAuthority("ADMIN")) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Se requiere el rol CLIENTE");
        }
        return asignarManualmente(solicitudId, tecnicoId);
    }

    @Transactional
    public com.upeu.assignment.dto.AsignacionOfertaResponse asignarManualmente(Long solicitudId, Long tecnicoId) {
        validarSolicitudAsignable(solicitudId);
        Optional<Asignacion> existente = asignacionRepository.findBySolicitudId(solicitudId);
        if (existente.isPresent()) {
            throw new IllegalStateException("La solicitud ya ha sido asignada.");
        }

        // Buscar la ultima busqueda de la solicitud
        AsignacionCandidato mejor = candidatoRepository
                .findFirstByBusqueda_SolicitudIdAndTecnicoId(solicitudId, tecnicoId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.BAD_REQUEST, "El tecnico no es candidato para esta solicitud"));

        AsignacionOferta oferta = AsignacionOferta.builder()
                .busqueda(mejor.getBusqueda())
                .candidato(mejor)
                .solicitudId(solicitudId)
                .tecnicoId(mejor.getTecnicoId())
                .estado("ENVIADA")
                .enviadaAt(Instant.now())
                .build();
        oferta = ofertaRepository.save(oferta);

        return asignacionMapper.toOfertaResponse(oferta);
    }

    @Transactional
    public AsignacionResponse aceptarOferta(Long ofertaId) {
        AsignacionOferta oferta = ofertaRepository.findById(ofertaId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Oferta no encontrada"));

        enforceTecnicoOwnership(oferta.getTecnicoId());

        Map<String, Boolean> cuenta;
        try {
            cuenta = msPaymentClient.cuentaActiva(oferta.getTecnicoId());
        } catch (Exception ex) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "No se pudo verificar la cuenta de desembolso. Intenta nuevamente.");
        }
        if (!Boolean.TRUE.equals(cuenta.get("activa"))) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Registra y activa tus datos de pago antes de aceptar el trabajo");
        }

        if (!"ENVIADA".equals(oferta.getEstado())) {
            throw new IllegalStateException("La oferta no estÃ¡ en estado ENVIADA");
        }

        com.upeu.assignment.dto.SolicitudResponse solicitud = obtenerSolicitudCompleta(oferta.getSolicitudId());
        if (solicitud.getFechaProgramada() != null
                && asignacionRepository.existsByTecnicoIdAndFechaProgramadaSnapshotAndEstadoIn(
                oferta.getTecnicoId(), solicitud.getFechaProgramada(), List.of("ASIGNADA", "EN_PROCESO"))) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "El tecnico ya tiene otro servicio programado en ese horario");
        }

        oferta.setEstado("ACEPTADA");
        oferta.setRespondidaAt(Instant.now());
        ofertaRepository.save(oferta);

        Asignacion asignacion = Asignacion.builder()
                .solicitudId(oferta.getSolicitudId())
                .tecnicoId(oferta.getTecnicoId())
                .oferta(oferta)
                .estado("ASIGNADA")
                .distanciaKmAceptada(oferta.getCandidato().getDistanciaKm())
                .calificacionTecnicoSnapshot(oferta.getCandidato().getScoreTotal())
                .fechaAsignacion(Instant.now())
                .fechaProgramadaSnapshot(solicitud.getFechaProgramada())
                .build();

        Asignacion guardada = asignacionRepository.save(asignacion);
        
        actualizarEstadoSolicitud(oferta.getSolicitudId(), "ASIGNADA", oferta.getTecnicoId());

        return asignacionMapper.toResponse(guardada);
    }

    @Transactional
    public com.upeu.assignment.dto.AsignacionOfertaResponse rechazarOferta(Long ofertaId) {
        AsignacionOferta oferta = ofertaRepository.findById(ofertaId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Oferta no encontrada"));

        enforceTecnicoOwnership(oferta.getTecnicoId());

        if (!"ENVIADA".equals(oferta.getEstado())) {
            throw new IllegalStateException("La oferta no estÃ¡ en estado ENVIADA");
        }

        oferta.setEstado("RECHAZADA");
        oferta.setRespondidaAt(Instant.now());
        ofertaRepository.save(oferta);

        com.upeu.assignment.dto.SolicitudResponse solicitud = obtenerSolicitudCompleta(oferta.getSolicitudId());
        actualizarEstadoSolicitud(oferta.getSolicitudId(),
                Boolean.TRUE.equals(solicitud.getRequiereCotizacion()) ? "COTIZACION_ACEPTADA" : "BUSCANDO_TECNICO", null);

        return asignacionMapper.toOfertaResponse(oferta);
    }

    @Transactional
    public com.upeu.assignment.dto.AsignacionOfertaResponse autoAsignar(Long solicitudId) {
        // Mantenemos esto por compatibilidad o fallback si el cliente lo llama directamente
        List<CandidatoDto> candidatos = obtenerCandidatos(solicitudId);
        if (candidatos.isEmpty()) {
            throw new AsignacionNoDisponibleException("No hay tecnicos disponibles");
        }
        return asignarManualmente(solicitudId, candidatos.get(0).getTecnicoId());
    }

    @Transactional(readOnly = true)
    public List<com.upeu.assignment.dto.AsignacionOfertaResponse> listarOfertasPorTecnico(Long tecnicoId) {
        enforceTecnicoOwnership(tecnicoId);
        return ofertaRepository.findByTecnicoIdOrderByEnviadaAtDesc(tecnicoId).stream()
                .map(asignacionMapper::toOfertaResponse)
                .toList();
    }

    @Transactional
    public com.upeu.assignment.dto.OfertaDetalleResponse obtenerDetalleOferta(Long ofertaId) {
        AsignacionOferta oferta = ofertaRepository.findById(ofertaId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Oferta no encontrada"));
        enforceTecnicoOwnership(oferta.getTecnicoId());
        com.upeu.assignment.dto.SolicitudResponse solicitud = obtenerSolicitudCompleta(oferta.getSolicitudId());
        if (oferta.getVistaAt() == null) {
            oferta.setVistaAt(Instant.now());
            ofertaRepository.save(oferta);
        }
        boolean aceptada = "ACEPTADA".equals(oferta.getEstado());
        Map<String, Object> cotizacion = Map.of();
        if (Boolean.TRUE.equals(solicitud.getRequiereCotizacion())) {
            try { cotizacion = msPaymentClient.cotizacionAceptada(solicitud.getId()); }
            catch (Exception ignored) { cotizacion = Map.of(); }
        }
        return com.upeu.assignment.dto.OfertaDetalleResponse.builder()
                .ofertaId(oferta.getId())
                .solicitudId(oferta.getSolicitudId())
                .tecnicoId(oferta.getTecnicoId())
                .estadoOferta(oferta.getEstado())
                .categoriaNombre(solicitud.getCategoriaNombre())
                .servicioNombre(solicitud.getServicioNombre())
                .descripcionProblema(solicitud.getDescripcion())
                .prioridad(solicitud.getPrioridad())
                .presupuestoCliente(solicitud.getPresupuestoCliente())
                .fechaProgramada(solicitud.getFechaProgramada())
                .distanciaKm(oferta.getCandidato() == null ? null : oferta.getCandidato().getDistanciaKm())
                .direccionTexto(aceptada ? solicitud.getDireccionTexto() : null)
                .referencia(aceptada ? solicitud.getReferencia() : null)
                .lat(aceptada ? solicitud.getLat() : null)
                .lng(aceptada ? solicitud.getLng() : null)
                .ubicacionExactaDisponible(aceptada)
                .archivos(solicitud.getArchivos() == null ? List.of() : solicitud.getArchivos())
                .enviadaAt(oferta.getEnviadaAt())
                .vistaAt(oferta.getVistaAt())
                .expiraAt(oferta.getExpiraAt())
                .cotizacionId(longValue(cotizacion.get("id")))
                .cotizacionVersion(integerValue(cotizacion.get("version")))
                .modalidadPrecio(stringValue(cotizacion.get("modalidadPrecio")))
                .alcanceCotizacion(stringValue(cotizacion.get("descripcion")))
                .totalCotizacion(decimalValue(cotizacion.get("total")))
                .monedaCotizacion(stringValue(cotizacion.get("moneda")))
                .build();
    }

    private Long longValue(Object value) { return value == null ? null : Long.valueOf(value.toString()); }
    private Integer integerValue(Object value) { return value == null ? null : Integer.valueOf(value.toString()); }
    private String stringValue(Object value) { return value == null ? null : value.toString(); }
    private java.math.BigDecimal decimalValue(Object value) { return value == null ? null : new java.math.BigDecimal(value.toString()); }

    @Transactional(readOnly = true)
    public List<AsignacionResponse> listarTrabajosPorTecnico(Long tecnicoId) {
        enforceTecnicoOwnership(tecnicoId);
        return asignacionRepository.findByTecnicoIdOrderByFechaAsignacionDesc(tecnicoId).stream()
                .map(asignacionMapper::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> historialPublicoTecnico(Long tecnicoId) {
        return asignacionRepository.findByTecnicoIdOrderByFechaAsignacionDesc(tecnicoId).stream()
                .map(asignacion -> {
                    com.upeu.assignment.dto.SolicitudResponse solicitud = obtenerSolicitudCompleta(asignacion.getSolicitudId());
                    Map<String, Object> item = new java.util.LinkedHashMap<>();
                    item.put("solicitudId", asignacion.getSolicitudId());
                    item.put("servicioNombre", solicitud.getServicioNombre());
                    item.put("categoriaNombre", solicitud.getCategoriaNombre());
                    item.put("estado", solicitud.getEstado());
                    item.put("fechaAsignacion", asignacion.getFechaAsignacion());
                    item.put("fechaProgramada", asignacion.getFechaProgramadaSnapshot());
                    return item;
                })
                .filter(item -> "FINALIZADA".equals(item.get("estado")))
                .toList();
    }
    private Optional<AsignacionCandidato> evaluarCandidato(TecnicoCercanoDto tecnico, AsignacionBusqueda busqueda, com.upeu.assignment.dto.SolicitudResponse solicitud) {
        if (solicitud != null && solicitud.getCategoriaCodigo() != null) {
            List<com.upeu.assignment.dto.EspecialidadResponse> especialidades = obtenerEspecialidades(tecnico.getTecnicoId());
            boolean tieneEspecialidad = especialidades.stream()
                    .anyMatch(e -> Boolean.TRUE.equals(e.getActivo()) && solicitud.getCategoriaCodigo().equalsIgnoreCase(e.getCategoriaCodigo()));
            if (!tieneEspecialidad) {
                return Optional.empty();
            }
        }

        Double promedioRanking = obtenerPromedioRanking(tecnico.getTecnicoId());
        
        double baseScore = (promedioRanking != null ? promedioRanking : (tecnico.getRanking() != null ? tecnico.getRanking() : 3.0)) * 10.0;
        double scoreTotal = Math.max(0, baseScore);

        return Optional.of(AsignacionCandidato.builder()
                .busqueda(busqueda)
                .tecnicoId(tecnico.getTecnicoId())
                .distanciaKm(tecnico.getDistanciaKm() != null ? tecnico.getDistanciaKm() : 0.0)
                .scoreTotal(scoreTotal)
                .estado("EVALUADO")
                .createdAt(Instant.now())
                .build());
    }

    private Double obtenerPromedioRanking(Long tecnicoId) {
        CircuitBreaker cb = circuitBreakerFactory.create("msReview");
        return cb.run(
                () -> {
                    Map<String, Object> reputacion = msReviewClient.getReputacion(tecnicoId);
                    if (reputacion != null && reputacion.containsKey("promedio") && reputacion.get("promedio") != null) {
                        return Double.valueOf(reputacion.get("promedio").toString());
                    }
                    return null;
                },
                ex -> {
                    log.warn("Fallo consultando ranking en MS7 para tecnicoId={}: {}", tecnicoId, ex.getMessage());
                    return null;
                }
        );
    }

    private List<TecnicoCercanoDto> obtenerTecnicosCercanos(Long solicitudId, Double radioKm) {
        CircuitBreaker cb = circuitBreakerFactory.create("msTechnician");
        return cb.run(
                () -> msTechnicianClient.obtenerTecnicosCercanos(solicitudId, radioKm),
                ex -> {
                    log.warn("Fallo consultando tecnicos cercanos para solicitudId={}: {}", solicitudId, ex.getMessage());
                    return List.of();
                }
        );
    }

    private List<TecnicoCercanoDto> obtenerTecnicosActivos() {
        CircuitBreaker cb = circuitBreakerFactory.create("msTechnician");
        return cb.run(
                () -> msTechnicianClient.listarTecnicos("ACTIVO", true).stream()
                        .map(this::toCandidatoTecnico)
                        .toList(),
                ex -> {
                    log.warn("Fallo consultando tecnicos activos en MS3: {}", ex.getMessage());
                    return List.of();
                }
        );
    }

    private TecnicoCercanoDto toCandidatoTecnico(TecnicoResponse tecnico) {
        return TecnicoCercanoDto.builder()
                .tecnicoId(tecnico.getId())
                .ranking(tecnico.getRanking())
                .distanciaKm(0.0)
                .build();
    }

    private com.upeu.assignment.dto.SolicitudResponse obtenerSolicitudCompleta(Long solicitudId) {
        CircuitBreaker cb = circuitBreakerFactory.create("msServiceRequest");
        return cb.run(
                () -> msServiceRequestClient.obtenerSolicitud(solicitudId),
                ex -> {
                    log.error("Fallo consultando solicitud completa en MS4 para solicitudId={}: {}", solicitudId, ex.getMessage());
                    throw new ResponseStatusException(
                            HttpStatus.SERVICE_UNAVAILABLE,
                            "No se pudo verificar la solicitud en MS4",
                            ex);
                }
        );
    }

    private com.upeu.assignment.dto.SolicitudResponse validarSolicitudAsignable(Long solicitudId) {
        com.upeu.assignment.dto.SolicitudResponse solicitud = obtenerSolicitudCompleta(solicitudId);
        if (solicitud == null || solicitud.getId() == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Solicitud no encontrada");
        }
        if (Boolean.TRUE.equals(solicitud.getRequiereCotizacion())) {
            if (!hasAuthority("ADMIN") && !hasAuthority("TRABAJADOR")) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                        "Las solicitudes con cotizacion son asignadas por un trabajador");
            }
            if (!"COTIZACION_ACEPTADA".equalsIgnoreCase(solicitud.getEstado())) {
                throw new ResponseStatusException(HttpStatus.CONFLICT,
                        "La solicitud debe estar en COTIZACION_ACEPTADA antes de asignar un tecnico");
            }
        } else {
            if (!"BUSCANDO_TECNICO".equalsIgnoreCase(solicitud.getEstado())) {
                throw new ResponseStatusException(HttpStatus.CONFLICT,
                        "La solicitud no esta disponible para buscar tecnico");
            }
            Long authUserId = currentAuthUserId();
            if (!hasAuthority("ADMIN") && (!hasAuthority("CLIENTE") || authUserId == null
                    || !authUserId.equals(solicitud.getClienteAuthUserId()))) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                        "No puedes seleccionar un tecnico para una solicitud de otro cliente");
            }
        }
        if (solicitud.getTecnicoAsignadoId() != null) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "La solicitud ya tiene un tecnico asignado");
        }
        return solicitud;
    }

    private Map<Long, TecnicoResponse> obtenerDetallesTecnicos() {
        CircuitBreaker cb = circuitBreakerFactory.create("msTechnician");
        return cb.run(
                () -> msTechnicianClient.listarTecnicos("ACTIVO", true).stream()
                        .collect(Collectors.toMap(TecnicoResponse::getId, item -> item)),
                ex -> Map.of());
    }

    private CandidatoDto toCandidatoDto(AsignacionCandidato candidato, TecnicoResponse tecnico) {
        List<String> especialidades = obtenerEspecialidades(candidato.getTecnicoId()).stream()
                .filter(e -> Boolean.TRUE.equals(e.getActivo()))
                .map(e -> e.getServicioCodigo() == null ? e.getCategoriaCodigo() : e.getServicioCodigo())
                .distinct()
                .toList();
        Double reputacion = obtenerPromedioRanking(candidato.getTecnicoId());
        return CandidatoDto.builder()
                .tecnicoId(candidato.getTecnicoId())
                .distanciaKm(candidato.getDistanciaKm())
                .scoreTotal(candidato.getScoreTotal())
                .estado(candidato.getEstado())
                .nombre(tecnico == null ? "Tecnico" : tecnico.getNombre())
                .descripcion(tecnico == null ? null : tecnico.getDescripcion())
                .ranking(reputacion != null ? reputacion : tecnico == null ? null : tecnico.getRanking())
                .especialidades(especialidades)
                .precioDesde(precioMinimo(candidato.getTecnicoId()))
                .tarifaVisita(tarifaVisitaMinima(candidato.getTecnicoId()))
                .contratadoPorMi(contratadoPorCliente(candidato.getTecnicoId()))
                .build();
    }

    private boolean contratadoPorCliente(Long tecnicoId) {
        Long authUserId = currentAuthUserId();
        if (!hasAuthority("CLIENTE") || authUserId == null) {
            return false;
        }
        return asignacionRepository.findByTecnicoIdOrderByFechaAsignacionDesc(tecnicoId).stream()
                .map(asignacion -> obtenerSolicitudCompleta(asignacion.getSolicitudId()))
                .anyMatch(solicitud -> authUserId.equals(solicitud.getClienteAuthUserId())
                        && "FINALIZADA".equals(solicitud.getEstado()));
    }

    private boolean contains(String value, String query) {
        return value != null && value.toLowerCase().contains(query);
    }

    private void enforceTecnicoOwnership(Long tecnicoId) {
        if (hasAuthority("ADMIN")) {
            return;
        }
        if (!hasAuthority("TECNICO")) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Se requiere el rol TECNICO");
        }
        Long authUserId = currentAuthUserId();
        if (authUserId == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Usuario no autenticado");
        }
        TecnicoResponse tecnico = msTechnicianClient.listarTecnicos(null, null).stream()
                .filter(item -> tecnicoId.equals(item.getId()))
                .findFirst()
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Tecnico no encontrado"));
        if (tecnico.getAuthUserId() == null || !authUserId.equals(tecnico.getAuthUserId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "No puedes operar ofertas de otro tecnico");
        }
    }

    private boolean hasAuthority(String authority) {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null) {
            return false;
        }
        return authentication.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .anyMatch(authority::equals);
    }

    private Long currentAuthUserId() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !(authentication.getPrincipal() instanceof Jwt jwt)) {
            return null;
        }
        Object uid = jwt.getClaim("uid");
        return uid == null ? null : Long.valueOf(uid.toString());
    }

    private List<com.upeu.assignment.dto.EspecialidadResponse> obtenerEspecialidades(Long tecnicoId) {
        CircuitBreaker cb = circuitBreakerFactory.create("msTechnician");
        return cb.run(
                () -> msTechnicianClient.listarEspecialidades(tecnicoId),
                ex -> {
                    log.warn("Fallo consultando especialidades en MS3 para tecnicoId={}: {}", tecnicoId, ex.getMessage());
                    return List.of();
                }
        );
    }

    private java.math.BigDecimal precioMinimo(Long tecnicoId) {
        return obtenerEspecialidades(tecnicoId).stream()
                .map(com.upeu.assignment.dto.EspecialidadResponse::getPrecioDesde)
                .filter(java.util.Objects::nonNull)
                .min(java.math.BigDecimal::compareTo).orElse(null);
    }

    private java.math.BigDecimal tarifaVisitaMinima(Long tecnicoId) {
        return obtenerEspecialidades(tecnicoId).stream()
                .map(com.upeu.assignment.dto.EspecialidadResponse::getTarifaVisita)
                .filter(java.util.Objects::nonNull)
                .min(java.math.BigDecimal::compareTo).orElse(null);
    }

    private List<com.upeu.assignment.dto.DisponibilidadResponse> obtenerDisponibilidad(Long tecnicoId) {
        CircuitBreaker cb = circuitBreakerFactory.create("msTechnician");
        return cb.run(
                () -> msTechnicianClient.listarDisponibilidad(tecnicoId),
                ex -> {
                    log.warn("Fallo consultando disponibilidad en MS3 para tecnicoId={}: {}", tecnicoId, ex.getMessage());
                    return List.of();
                }
        );
    }

    private void actualizarEstadoSolicitud(Long solicitudId, String estado, Long tecnicoId) {
        CircuitBreaker cb = circuitBreakerFactory.create("msServiceRequest");
        cb.run(
                () -> {
                    msServiceRequestClient.actualizarEstado(solicitudId,
                            ActualizarEstadoSolicitudRequest.builder()
                                    .estado(estado)
                                    .tecnicoId(tecnicoId)
                                    .build());
                    return null;
                },
                ex -> {
                    log.error("Fallo actualizando estado en MS-SERVICE-REQUEST para solicitudId={}: {}", solicitudId, ex.getMessage());
                    throw new ResponseStatusException(
                            HttpStatus.SERVICE_UNAVAILABLE,
                            "No se pudo sincronizar la asignacion con MS4",
                            ex);
                }
        );
    }

    private ConfigRegla reglaPorDefecto() {
        return ConfigRegla.builder()
                .nombre("DEFAULT")
                .radioInicialKm(5.0)
                .radioMaximoKm(15.0)
                .maxCandidatos(5)
                .timeoutAlertaSegundos(60)
                .activo(true)
                .build();
    }

    @Transactional(readOnly = true)
    public com.upeu.assignment.dto.TecnicoResponse obtenerTecnicoInterno(Long tecnicoId) {
        return msTechnicianClient.listarTecnicos(null, null).stream()
                .filter(tecnico -> tecnicoId.equals(tecnico.getId()))
                .findFirst()
                .orElseThrow(() -> new org.springframework.web.server.ResponseStatusException(
                        org.springframework.http.HttpStatus.NOT_FOUND, "Tecnico no encontrado"));
    }
}
