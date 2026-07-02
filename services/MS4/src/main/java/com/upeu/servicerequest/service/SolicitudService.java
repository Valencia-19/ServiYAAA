package com.upeu.servicerequest.service;

import com.upeu.servicerequest.client.ClienteProfileClient;
import com.upeu.servicerequest.dto.request.ActualizarEstadoSolicitudRequest;
import com.upeu.servicerequest.dto.request.CancelarSolicitudRequest;
import com.upeu.servicerequest.dto.request.CrearSolicitudArchivoRequest;
import com.upeu.servicerequest.dto.request.CrearSolicitudRequest;
import com.upeu.servicerequest.dto.response.SolicitudArchivoResponse;
import com.upeu.servicerequest.dto.response.SolicitudCancelacionResponse;
import com.upeu.servicerequest.dto.response.SolicitudEstadoHistorialResponse;
import com.upeu.servicerequest.dto.response.SolicitudResponse;
import com.upeu.servicerequest.entity.CategoriaServicio;
import com.upeu.servicerequest.entity.EstadoSolicitud;
import com.upeu.servicerequest.entity.OutboxEvent;
import com.upeu.servicerequest.entity.ServicioCatalogo;
import com.upeu.servicerequest.entity.SolicitudArchivo;
import com.upeu.servicerequest.entity.SolicitudCancelacion;
import com.upeu.servicerequest.entity.SolicitudEstadoHistorial;
import com.upeu.servicerequest.entity.SolicitudServicio;
import com.upeu.servicerequest.repository.CategoriaServicioRepository;
import com.upeu.servicerequest.repository.OutboxEventRepository;
import com.upeu.servicerequest.repository.ServicioCatalogoRepository;
import com.upeu.servicerequest.repository.SolicitudArchivoRepository;
import com.upeu.servicerequest.repository.SolicitudCancelacionRepository;
import com.upeu.servicerequest.repository.SolicitudEstadoHistorialRepository;
import com.upeu.servicerequest.repository.SolicitudRepository;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.io.IOException;
import java.net.MalformedURLException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import java.util.Set;

@Service
@RequiredArgsConstructor
@Slf4j
public class SolicitudService {
    private static final long MAX_ARCHIVO_BYTES = 10L * 1024L * 1024L;
    private static final Set<String> TIPOS_ARCHIVO = Set.of("image/jpeg", "image/png", "image/webp", "application/pdf");
    private final SolicitudRepository solicitudRepository;
    private final CategoriaServicioRepository categoriaServicioRepository;
    private final ServicioCatalogoRepository servicioCatalogoRepository;
    private final SolicitudArchivoRepository solicitudArchivoRepository;
    private final SolicitudEstadoHistorialRepository solicitudEstadoHistorialRepository;
    private final SolicitudCancelacionRepository solicitudCancelacionRepository;
    private final OutboxEventRepository outboxEventRepository;
    private final ClienteProfileClient clienteProfileClient;

    @Value("${serviya.files.upload-dir:uploads/ms4-solicitudes}")
    private String uploadDir;

    @Transactional
    public SolicitudResponse crear(@Valid CrearSolicitudRequest request) {
        ClienteProfileClient.ClienteSummary clienteActual = resolveClienteActualIfNeeded(request.getClienteId());
        CategoriaServicio categoria = categoriaServicioRepository.findById(request.getCategoriaId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Categoria no encontrada"));
        ServicioCatalogo servicio = servicioCatalogoRepository.findByIdAndCategoriaId(request.getServicioId(), request.getCategoriaId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Servicio no encontrado"));
        String estadoInicial = Boolean.TRUE.equals(request.getRequiereCotizacion()) ? "EN_REVISION" : "BUSCANDO_TECNICO";
        SolicitudServicio s = SolicitudServicio.builder()
                .codigo(generateCode())
                .clienteId(clienteActual != null ? clienteActual.id() : request.getClienteId())
                .clienteAuthUserId(clienteActual != null ? clienteActual.authUserId() : null)
                .categoria(categoria)
                .servicio(servicio)
                .descripcion(request.getDescripcion())
                .direccionTexto(request.getDireccionTexto())
                .referencia(request.getReferencia())
                .lat(request.getLat())
                .lng(request.getLng())
                .estado(estadoInicial)
                .prioridad(request.getPrioridad() == null || request.getPrioridad().isBlank() ? "NORMAL" : request.getPrioridad().trim().toUpperCase())
                .tecnicoAsignadoId(null)
                .asignacionId(null)
                .precioEstimado(Boolean.TRUE.equals(request.getRequiereCotizacion())
                        ? null
                        : servicio.getPrecioBaseReferencial())
                .requiereCotizacion(request.getRequiereCotizacion())
                .presupuestoCliente(request.getPresupuestoCliente())
                .fechaProgramada(request.getFechaProgramada())
                .fechaFinalizacion(null)
                .motivoCancelacion(null)
                .createdAt(Instant.now())
                .updatedAt(null)
                .build();
        SolicitudServicio saved = solicitudRepository.save(s);
        if (request.getArchivos() != null) {
            request.getArchivos().forEach(archivoRequest -> solicitudArchivoRepository.save(mapArchivo(saved, archivoRequest)));
        }
        registrarHistorial(saved, null, estadoInicial, "CLIENTE", saved.getClienteId(), "Solicitud registrada");
        registrarEvento(saved, "service_request.created.v1", "{\"solicitudId\":" + saved.getId() + ",\"estado\":\"" + estadoInicial + "\"}");
        log.info("Solicitud creada id={} estado={}", saved.getId(), saved.getEstado());
        return obtener(saved.getId());
    }

    @Transactional(readOnly = true)
    public SolicitudResponse obtener(Long id) {
        log.debug("Buscando solicitud id={}", id);
        SolicitudServicio solicitud = ensureSolicitud(id);
        enforceClienteOwnership(solicitud);
        return toResponse(solicitud);
    }

    @Transactional(readOnly = true)
    public List<SolicitudResponse> listarPorCliente(Long clienteId) {
        if (isClienteRequest() && !isPrivilegedRequest()) {
            Long authUserId = currentAuthUserId();
            if (authUserId == null) {
                throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Usuario no autenticado");
            }
            return solicitudRepository.findByClienteAuthUserIdOrderByCreatedAtDesc(authUserId).stream()
                    .map(this::toResponse)
                    .toList();
        }
        return solicitudRepository.findByClienteIdOrderByCreatedAtDesc(clienteId).stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public List<SolicitudResponse> listarRecientes() {
        return solicitudRepository.findAll().stream()
                .sorted(Comparator.comparing(SolicitudServicio::getCreatedAt, Comparator.nullsLast(Comparator.reverseOrder())))
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<SolicitudResponse> listarRecientesPorCotizacion(Boolean requiereCotizacion) {
        if (requiereCotizacion == null) {
            return listarRecientes();
        }
        return solicitudRepository.findByRequiereCotizacionOrderByCreatedAtDesc(requiereCotizacion).stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public void actualizarEstado(Long id, @Valid ActualizarEstadoSolicitudRequest request) {
        SolicitudServicio s = ensureSolicitud(id);
        String estadoAnterior = s.getEstado();
        s.setEstado(normalizarEstado(request.getEstado()));
        if (request.getTecnicoId() != null) {
            s.setTecnicoAsignadoId(request.getTecnicoId());
        }
        if ("FINALIZADA".equalsIgnoreCase(s.getEstado())) {
            s.setFechaFinalizacion(Instant.now());
        }
        s.setUpdatedAt(Instant.now());
        solicitudRepository.save(s);
        registrarHistorial(s, estadoAnterior, s.getEstado(), currentActorType(), currentAuthUserId(), request.getMotivo());
        registrarEvento(s, "service_request.state_changed.v1",
                "{\"solicitudId\":" + s.getId() + ",\"estado\":\"" + s.getEstado() + "\"}");
        log.info("Solicitud id={} actualizada a estado={} tecnicoId={}", id, s.getEstado(), s.getTecnicoAsignadoId());
    }

    @Transactional(readOnly = true)
    public List<SolicitudEstadoHistorialResponse> historial(Long solicitudId) {
        SolicitudServicio solicitud = ensureSolicitud(solicitudId);
        enforceClienteOwnership(solicitud);
        return solicitudEstadoHistorialRepository.findBySolicitudIdOrderByCreatedAtAsc(solicitudId)
                .stream()
                .map(this::toHistorialResponse)
                .toList();
    }

    @Transactional
    public SolicitudArchivoResponse agregarArchivo(Long solicitudId, @Valid CrearSolicitudArchivoRequest request) {
        SolicitudServicio solicitud = ensureSolicitud(solicitudId);
        enforceClienteOwnership(solicitud);
        SolicitudArchivo saved = solicitudArchivoRepository.save(mapArchivo(solicitud, request));
        registrarEvento(solicitud, "service_request.attachment_added.v1",
                "{\"solicitudId\":" + solicitudId + ",\"archivo\":\"" + request.getNombre() + "\"}");
        return toArchivoResponse(saved);
    }

    @Transactional
    public SolicitudArchivoResponse agregarArchivoReal(Long solicitudId, MultipartFile archivo, String descripcion) {
        SolicitudServicio solicitud = ensureSolicitud(solicitudId);
        enforceClienteOwnership(solicitud);
        if (archivo == null || archivo.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Selecciona un archivo");
        }
        if (archivo.getSize() > MAX_ARCHIVO_BYTES) {
            throw new ResponseStatusException(HttpStatus.PAYLOAD_TOO_LARGE, "El archivo no debe superar 10 MB");
        }
        String contentType = archivo.getContentType();
        if (contentType == null || !TIPOS_ARCHIVO.contains(contentType)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Solo se permiten JPG, PNG, WEBP o PDF");
        }
        String original = org.springframework.util.StringUtils.cleanPath(
                archivo.getOriginalFilename() == null ? "evidencia" : archivo.getOriginalFilename());
        String safeName = original.replaceAll("[^a-zA-Z0-9._-]", "_");
        String storedName = "solicitud-" + solicitudId + "-" + UUID.randomUUID() + "-" + safeName;
        Path directory = uploadsPath();
        Path target = directory.resolve(storedName).normalize();
        if (!target.startsWith(directory)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Nombre de archivo invalido");
        }
        try {
            Files.createDirectories(directory);
            Files.copy(archivo.getInputStream(), target, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException ex) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "No se pudo guardar la evidencia");
        }
        CrearSolicitudArchivoRequest request = new CrearSolicitudArchivoRequest(
                original, contentType, "/api/v1/solicitudes/archivos/archivo/" + storedName,
                archivo.getSize(), descripcion);
        return agregarArchivo(solicitudId, request);
    }

    @Transactional(readOnly = true)
    public ArchivoSolicitud descargarArchivo(String fileName) {
        String clean = org.springframework.util.StringUtils.cleanPath(fileName);
        String url = "/api/v1/solicitudes/archivos/archivo/" + clean;
        if (solicitudArchivoRepository.findAll().stream().noneMatch(item -> url.equals(item.getArchivoUrl()))) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Archivo no encontrado");
        }
        Path file = uploadsPath().resolve(clean).normalize();
        if (!file.startsWith(uploadsPath())) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Ruta invalida");
        try {
            Resource resource = new UrlResource(file.toUri());
            if (!resource.exists() || !resource.isReadable()) {
                throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Archivo no disponible");
            }
            String type = Files.probeContentType(file);
            return new ArchivoSolicitud(resource, type == null ? "application/octet-stream" : type, clean);
        } catch (MalformedURLException ex) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Ruta invalida");
        } catch (IOException ex) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "No se pudo leer el archivo");
        }
    }

    private Path uploadsPath() { return Paths.get(uploadDir).toAbsolutePath().normalize(); }

    public record ArchivoSolicitud(Resource resource, String contentType, String fileName) {}

    @Transactional
    public SolicitudResponse cancelar(Long solicitudId, @Valid CancelarSolicitudRequest request) {
        SolicitudServicio solicitud = ensureSolicitud(solicitudId);
        enforceClienteOwnership(solicitud);
        String estadoAnterior = solicitud.getEstado();
        solicitud.setEstado("CANCELADA");
        solicitud.setMotivoCancelacion(request.getMotivo());
        solicitud.setUpdatedAt(Instant.now());
        SolicitudCancelacion cancelacion = solicitudCancelacionRepository.findBySolicitudId(solicitudId)
                .orElseGet(() -> SolicitudCancelacion.builder()
                        .solicitud(solicitud)
                        .createdAt(Instant.now())
                        .build());
        cancelacion.setSolicitud(solicitud);
        cancelacion.setMotivo(request.getMotivo());
        cancelacion.setCanceladoPorId(resolveActorId(solicitud, request));
        cancelacion.setCanceladoPorTipo(resolveActorTipo(request));
        cancelacion.setPenalidad(BigDecimal.ZERO);
        cancelacion.setCreatedAt(Instant.now());
        solicitud.setCancelacion(cancelacion);
        solicitudRepository.save(solicitud);
        registrarHistorial(solicitud, estadoAnterior, "CANCELADA", resolveActorTipo(request), resolveActorId(solicitud, request), request.getMotivo());
        registrarEvento(solicitud, "service_request.cancelled.v1",
                "{\"solicitudId\":" + solicitudId + ",\"motivo\":\"" + request.getMotivo() + "\"}");
        return obtener(solicitudId);
    }

    private SolicitudServicio ensureSolicitud(Long id) {
        return solicitudRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Solicitud no encontrada"));
    }

    private String generateCode() {
        return "SOL-" + System.currentTimeMillis();
    }

    private String normalizarEstado(String estado) {
        try {
            return EstadoSolicitud.valueOf(estado.trim().toUpperCase()).name();
        } catch (IllegalArgumentException ex) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Estado de solicitud no permitido: " + estado);
        }
    }

    private SolicitudArchivo mapArchivo(SolicitudServicio solicitud, CrearSolicitudArchivoRequest request) {
        return SolicitudArchivo.builder()
                .solicitud(solicitud)
                .nombre(request.getNombre())
                .tipo(request.getTipo())
                .archivoUrl(request.getArchivoUrl())
                .tamanoBytes(request.getTamanoBytes())
                .descripcion(request.getDescripcion())
                .uploadedByAuthUserId(currentAuthUserId())
                .createdAt(Instant.now())
                .build();
    }

    private void registrarHistorial(SolicitudServicio solicitud, String anterior, String nuevo, String actorTipo, Long actorId, String motivo) {
        solicitudEstadoHistorialRepository.save(SolicitudEstadoHistorial.builder()
                .solicitud(solicitud)
                .estadoAnterior(anterior)
                .estadoNuevo(nuevo)
                .actorTipo(actorTipo == null ? "SISTEMA" : actorTipo)
                .actorId(actorId)
                .motivo(motivo)
                .createdAt(Instant.now())
                .build());
    }

    private void registrarEvento(SolicitudServicio solicitud, String eventType, String payload) {
        outboxEventRepository.save(OutboxEvent.builder()
                .eventId(UUID.randomUUID().toString())
                .aggregateType("SERVICE_REQUEST")
                .aggregateId(String.valueOf(solicitud.getId()))
                .eventType(eventType)
                .topic("serviya.ms4.events")
                .payload(payload)
                .status("PENDIENTE")
                .publishedAt(null)
                .createdAt(Instant.now())
                .build());
    }

    private SolicitudResponse toResponse(SolicitudServicio s) {
        return SolicitudResponse.builder()
                .id(s.getId())
                .codigo(s.getCodigo())
                .clienteId(s.getClienteId())
                .clienteAuthUserId(s.getClienteAuthUserId())
                .categoriaId(s.getCategoria() == null ? null : s.getCategoria().getId())
                .categoriaCodigo(s.getCategoria() == null ? null : s.getCategoria().getCodigo())
                .categoriaNombre(s.getCategoria() == null ? null : s.getCategoria().getNombre())
                .servicioId(s.getServicio() == null ? null : s.getServicio().getId())
                .servicioCodigo(s.getServicio() == null ? null : s.getServicio().getCodigo())
                .servicioNombre(s.getServicio() == null ? null : s.getServicio().getNombre())
                .descripcion(s.getDescripcion())
                .direccionTexto(s.getDireccionTexto())
                .referencia(s.getReferencia())
                .lat(s.getLat())
                .lng(s.getLng())
                .estado(s.getEstado())
                .prioridad(s.getPrioridad())
                .tecnicoAsignadoId(s.getTecnicoAsignadoId())
                .asignacionId(s.getAsignacionId())
                .precioEstimado(s.getPrecioEstimado())
                .requiereCotizacion(s.getRequiereCotizacion())
                .presupuestoCliente(s.getPresupuestoCliente())
                .fechaProgramada(s.getFechaProgramada())
                .fechaFinalizacion(s.getFechaFinalizacion())
                .motivoCancelacion(s.getMotivoCancelacion())
                .createdAt(s.getCreatedAt())
                .updatedAt(s.getUpdatedAt())
                .archivos(solicitudArchivoRepository.findBySolicitudIdOrderByCreatedAtAsc(s.getId()).stream().map(this::toArchivoResponse).toList())
                .historial(solicitudEstadoHistorialRepository.findBySolicitudIdOrderByCreatedAtAsc(s.getId()).stream().map(this::toHistorialResponse).toList())
                .cancelacion(solicitudCancelacionRepository.findBySolicitudId(s.getId()).map(this::toCancelacionResponse).orElse(null))
                .build();
    }

    private SolicitudArchivoResponse toArchivoResponse(SolicitudArchivo archivo) {
        return SolicitudArchivoResponse.builder()
                .id(archivo.getId())
                .solicitudId(archivo.getSolicitud() == null ? null : archivo.getSolicitud().getId())
                .nombre(archivo.getNombre())
                .tipo(archivo.getTipo())
                .archivoUrl(archivo.getArchivoUrl())
                .tamanoBytes(archivo.getTamanoBytes())
                .descripcion(archivo.getDescripcion())
                .uploadedByAuthUserId(archivo.getUploadedByAuthUserId())
                .createdAt(archivo.getCreatedAt())
                .build();
    }

    private SolicitudEstadoHistorialResponse toHistorialResponse(SolicitudEstadoHistorial item) {
        return SolicitudEstadoHistorialResponse.builder()
                .id(item.getId())
                .solicitudId(item.getSolicitud() == null ? null : item.getSolicitud().getId())
                .estadoAnterior(item.getEstadoAnterior())
                .estadoNuevo(item.getEstadoNuevo())
                .actorTipo(item.getActorTipo())
                .actorId(item.getActorId())
                .motivo(item.getMotivo())
                .createdAt(item.getCreatedAt())
                .build();
    }

    private SolicitudCancelacionResponse toCancelacionResponse(SolicitudCancelacion cancelacion) {
        return SolicitudCancelacionResponse.builder()
                .id(cancelacion.getId())
                .solicitudId(cancelacion.getSolicitud() == null ? null : cancelacion.getSolicitud().getId())
                .motivo(cancelacion.getMotivo())
                .canceladoPorTipo(cancelacion.getCanceladoPorTipo())
                .canceladoPorId(cancelacion.getCanceladoPorId())
                .penalidad(cancelacion.getPenalidad())
                .createdAt(cancelacion.getCreatedAt())
                .build();
    }

    private ClienteProfileClient.ClienteSummary resolveClienteActualIfNeeded(Long requestedClienteId) {
        if (!isClienteRequest() || isPrivilegedRequest()) {
            if (requestedClienteId == null) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "clienteId es requerido");
            }
            return null;
        }
        Long authUserId = currentAuthUserId();
        if (authUserId == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Usuario no autenticado");
        }
        ClienteProfileClient.ClienteSummary cliente = clienteProfileClient.obtenerClientePorAuthUserId(authUserId);
        if (requestedClienteId != null && !requestedClienteId.equals(cliente.id())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "clienteId no corresponde al usuario autenticado");
        }
        return cliente;
    }

    private void enforceClienteOwnership(SolicitudServicio solicitud) {
        if (!isClienteRequest() || isPrivilegedRequest()) {
            return;
        }
        Long authUserId = currentAuthUserId();
        if (authUserId == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Usuario no autenticado");
        }
        if (solicitud.getClienteAuthUserId() == null || !authUserId.equals(solicitud.getClienteAuthUserId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "No tienes acceso a esta solicitud");
        }
    }

    private Long resolveActorId(SolicitudServicio solicitud, CancelarSolicitudRequest request) {
        if (isClienteRequest() && !isPrivilegedRequest()) {
            return solicitud.getClienteId();
        }
        return request.getCanceladoPorId();
    }

    private String resolveActorTipo(CancelarSolicitudRequest request) {
        if (isClienteRequest() && !isPrivilegedRequest()) {
            return "CLIENTE";
        }
        return request.getCanceladoPorTipo();
    }

    private boolean isClienteRequest() {
        return hasAuthority("CLIENTE");
    }

    private boolean isPrivilegedRequest() {
        return hasAuthority("ADMIN") || hasAuthority("TRABAJADOR") || hasAuthority("ROLE_INTERNAL");
    }

    private String currentActorType() {
        if (hasAuthority("TRABAJADOR")) {
            return "TRABAJADOR";
        }
        if (hasAuthority("ADMIN")) {
            return "ADMIN";
        }
        if (hasAuthority("TECNICO")) {
            return "TECNICO";
        }
        if (hasAuthority("CLIENTE")) {
            return "CLIENTE";
        }
        return "SISTEMA";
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
        return jwt.getClaim("uid");
    }
}
