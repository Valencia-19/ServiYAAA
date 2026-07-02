package com.upeu.technician.service;

import com.upeu.technician.client.MsAuthClient;
import com.upeu.technician.client.MsServiceRequestClient;
import com.upeu.technician.dto.AssignRoleRequest;
import com.upeu.technician.dto.SolicitudDto;
import com.upeu.technician.dto.request.ActualizarRankingRequest;
import com.upeu.technician.dto.request.ActualizarTecnicoRequest;
import com.upeu.technician.dto.request.ActualizarUbicacionRequest;
import com.upeu.technician.dto.request.CrearTecnicoRequest;
import com.upeu.technician.dto.response.TecnicoAdminResumenResponse;
import com.upeu.technician.dto.response.TecnicoCercanoDto;
import com.upeu.technician.dto.response.TecnicoResponse;
import com.upeu.technician.entity.PostulacionTecnico;
import com.upeu.technician.entity.Tecnico;
import com.upeu.technician.repository.PostulacionTecnicoRepository;
import com.upeu.technician.repository.TecnicoRepository;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

@Service
@Slf4j
@RequiredArgsConstructor
public class TecnicoService {
    private final TecnicoRepository tecnicoRepository;
    private final PostulacionTecnicoRepository postulacionRepository;
    private final MsServiceRequestClient msServiceRequestClient;
    private final MsAuthClient msAuthClient;

    @Transactional
    public TecnicoResponse crear(@Valid CrearTecnicoRequest request) {
        Tecnico t = Tecnico.builder()
                .nombre(request.getNombre())
                .email(request.getEmail())
                .telefono(request.getTelefono())
                .lat(null)
                .lng(null)
                .ranking(0.0)
                .activo(true)
                .estado("ACTIVO")
                .createdAt(Instant.now())
                .updatedAt(null)
                .build();
        return toResponse(tecnicoRepository.save(t));
    }

    @Transactional(readOnly = true)
    public List<TecnicoResponse> listar(String estado, Boolean activo) {
        return tecnicoRepository.findAll().stream()
                .filter(t -> estado == null || estado.isBlank() || estado.equalsIgnoreCase(t.getEstado()))
                .filter(t -> activo == null || activo.equals(t.getActivo()))
                .sorted(Comparator.comparing(Tecnico::getCreatedAt, Comparator.nullsLast(Comparator.reverseOrder())))
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public TecnicoAdminResumenResponse resumenAdmin() {
        long activos = tecnicoRepository.countByActivoTrue();
        long inactivos = tecnicoRepository.countByActivoFalse();
        return TecnicoAdminResumenResponse.builder()
                .totalTecnicos(tecnicoRepository.count())
                .tecnicosActivos(activos)
                .tecnicosInactivos(inactivos)
                .postulacionesPendientes(postulacionRepository.countByEstado(PostulacionTecnico.PENDIENTE))
                .postulacionesAprobadas(postulacionRepository.countByEstado(PostulacionTecnico.APROBADA))
                .postulacionesRechazadas(postulacionRepository.countByEstado(PostulacionTecnico.RECHAZADA))
                .build();
    }

    @Transactional(readOnly = true)
    public TecnicoResponse obtener(Long id) {
        return tecnicoRepository.findById(id)
                .map(this::toResponse)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Técnico no encontrado"));
    }

    @Transactional(readOnly = true)
    public TecnicoResponse obtenerPorAuthUserId(Long authUserId) {
        return tecnicoRepository.findByAuthUserId(authUserId)
                .map(this::toResponse)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "No existe un perfil tecnico para el usuario autenticado"));
    }

    @Transactional
    public TecnicoResponse actualizar(Long id, Long authUserId, boolean esAdmin, @Valid ActualizarTecnicoRequest request) {
        Tecnico t = obtenerPropio(id, authUserId, esAdmin);
        t.setNombre(request.getNombre());
        t.setTelefono(request.getTelefono());
        t.setDescripcion(request.getDescripcion());
        if (request.getActivo() != null) {
            t.setActivo(request.getActivo());
        }
        t.setUpdatedAt(Instant.now());
        return toResponse(tecnicoRepository.save(t));
    }

    @Transactional
    public TecnicoResponse deshabilitar(Long id) {
        Tecnico tecnico = tecnicoRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Tecnico no encontrado"));
        sincronizarRolTecnico(tecnico, false);
        tecnico.setActivo(false);
        tecnico.setEstado("INACTIVO");
        tecnico.setUpdatedAt(Instant.now());
        return toResponse(tecnicoRepository.save(tecnico));
    }

    @Transactional
    public TecnicoResponse habilitar(Long id) {
        Tecnico tecnico = tecnicoRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Tecnico no encontrado"));
        sincronizarRolTecnico(tecnico, true);
        tecnico.setActivo(true);
        tecnico.setEstado("ACTIVO");
        tecnico.setUpdatedAt(Instant.now());
        return toResponse(tecnicoRepository.save(tecnico));
    }

    @Transactional    public void eliminar(Long id) {
        if (!tecnicoRepository.existsById(id)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Técnico no encontrado");
        }
        tecnicoRepository.deleteById(id);
    }

    @Transactional
    public TecnicoResponse actualizarUbicacion(Long id, Long authUserId, boolean esAdmin,
                                                @Valid ActualizarUbicacionRequest request) {
        Tecnico t = obtenerPropio(id, authUserId, esAdmin);
        t.setLat(request.getLat());
        t.setLng(request.getLng());
        t.setUpdatedAt(Instant.now());
        return toResponse(tecnicoRepository.save(t));
    }

    @Transactional
    public TecnicoResponse actualizarRanking(Long id, @Valid ActualizarRankingRequest request) {
        Tecnico t = tecnicoRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Técnico no encontrado"));
        t.setRanking(request.getRanking());
        t.setUpdatedAt(Instant.now());
        return toResponse(tecnicoRepository.save(t));
    }

    /**
     * Crea (o reactiva, si ya existia de una postulacion anterior) el perfil tecnico
     * a partir de una postulacion aprobada por el admin. Idempotente respecto a authUserId.
     */
    @Transactional
    public Tecnico crearOActivarDesdePostulacion(Long authUserId, Long clienteId, Long postulacionId,
                                                  String nombre, String email, String telefono, String descripcion) {
        Tecnico tecnico = tecnicoRepository.findByAuthUserId(authUserId).orElse(null);
        Instant ahora = Instant.now();
        if (tecnico == null) {
            tecnico = Tecnico.builder()
                    .authUserId(authUserId)
                    .clienteId(clienteId)
                    .postulacionId(postulacionId)
                    .nombre(nombre)
                    .email(email)
                    .telefono(telefono)
                    .descripcion(descripcion)
                    .ranking(0.0)
                    .activo(true)
                    .estado("ACTIVO")
                    .createdAt(ahora)
                    .build();
        } else {
            tecnico.setPostulacionId(postulacionId);
            tecnico.setClienteId(clienteId);
            tecnico.setNombre(nombre);
            tecnico.setEmail(email);
            tecnico.setTelefono(telefono);
            tecnico.setDescripcion(descripcion);
            tecnico.setActivo(true);
            tecnico.setEstado("ACTIVO");
            tecnico.setUpdatedAt(ahora);
        }
        return tecnicoRepository.save(tecnico);
    }

    private void sincronizarRolTecnico(Tecnico tecnico, boolean habilitar) {
        if (tecnico.getAuthUserId() == null) {
            return;
        }
        try {
            if (habilitar) {
                msAuthClient.asignarRol(tecnico.getAuthUserId(), new AssignRoleRequest("TECNICO"));
            } else {
                msAuthClient.quitarRol(tecnico.getAuthUserId(), "TECNICO");
            }
        } catch (Exception ex) {
            log.error("No se pudo sincronizar rol TECNICO en MS1 para authUserId={}", tecnico.getAuthUserId(), ex);
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,
                    "No se pudo sincronizar el rol TECNICO en Auth. Intenta nuevamente.");
        }
    }
    private Tecnico obtenerPropio(Long tecnicoId, Long authUserId, boolean esAdmin) {
        Tecnico tecnico = tecnicoRepository.findById(tecnicoId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Tecnico no encontrado"));
        if (!esAdmin && Boolean.FALSE.equals(tecnico.getActivo())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "Tu funcionalidad de tecnico esta deshabilitada por un administrador");
        }
        if (!esAdmin && (tecnico.getAuthUserId() == null || !tecnico.getAuthUserId().equals(authUserId))) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "No puedes modificar la ubicacion de otro tecnico");
        }
        return tecnico;
    }

    @Transactional(readOnly = true)
    public List<TecnicoCercanoDto> buscarCercanosPorSolicitud(Long solicitudId, Double radioKm) {
        SolicitudDto solicitud = obtenerSolicitud(solicitudId);
        if (solicitud == null || solicitud.getLat() == null || solicitud.getLng() == null) {
            return List.of();
        }

        return tecnicoRepository.findByActivoTrue().stream()
                .filter(t -> t.getLat() != null && t.getLng() != null)
                .map(t -> {
                    double distancia = haversineKm(solicitud.getLat(), solicitud.getLng(), t.getLat(), t.getLng());
                    return TecnicoCercanoDto.builder()
                            .tecnicoId(t.getId())
                            .ranking(t.getRanking())
                            .distanciaKm(distancia)
                            .build();
                })
                .filter(d -> radioKm == null || d.getDistanciaKm() == null || d.getDistanciaKm() <= radioKm)
                .sorted(Comparator.comparing(TecnicoCercanoDto::getDistanciaKm, Comparator.nullsLast(Double::compareTo)))
                .collect(Collectors.toList());
    }

    private SolicitudDto obtenerSolicitud(Long solicitudId) {
        try {
            return msServiceRequestClient.obtenerSolicitud(solicitudId);
        } catch (Exception ex) {
            log.warn("Fallo consultando solicitudId={}", solicitudId, ex);
            return null;
        }
    }

    private TecnicoResponse toResponse(Tecnico t) {
        return TecnicoResponse.builder()
                .id(t.getId())
                .authUserId(t.getAuthUserId())
                .clienteId(t.getClienteId())
                .postulacionId(t.getPostulacionId())
                .nombre(t.getNombre())
                .email(t.getEmail())
                .telefono(t.getTelefono())
                .descripcion(t.getDescripcion())
                .lat(t.getLat())
                .lng(t.getLng())
                .ranking(t.getRanking())
                .activo(t.getActivo())
                .estado(t.getEstado())
                .createdAt(t.getCreatedAt())
                .updatedAt(t.getUpdatedAt())
                .build();
    }

    private double haversineKm(double lat1, double lon1, double lat2, double lon2) {
        double r = 6371.0;
        double dLat = Math.toRadians(lat2 - lat1);
        double dLon = Math.toRadians(lon2 - lon1);
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2))
                * Math.sin(dLon / 2) * Math.sin(dLon / 2);
        double c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
        return r * c;
    }
}
