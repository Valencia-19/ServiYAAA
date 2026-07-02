package com.upeu.technician.service;

import com.upeu.technician.client.MsNotificationClient;
import com.upeu.technician.client.MsUserClient;
import com.upeu.technician.dto.request.CrearPromocionRequest;
import com.upeu.technician.dto.request.RevisarPromocionRequest;
import com.upeu.technician.dto.response.PromocionResponse;
import com.upeu.technician.entity.Tecnico;
import com.upeu.technician.entity.TecnicoPromocion;
import com.upeu.technician.repository.TecnicoPromocionRepository;
import com.upeu.technician.repository.TecnicoRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
@Slf4j
public class PromocionService {
    private final TecnicoPromocionRepository promocionRepository;
    private final TecnicoRepository tecnicoRepository;
    private final MsUserClient msUserClient;
    private final MsNotificationClient msNotificationClient;

    @Transactional
    public PromocionResponse crear(Long authUserId, CrearPromocionRequest request) {
        Tecnico tecnico = tecnicoRepository.findByAuthUserId(authUserId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Perfil técnico no encontrado"));
        if (!Boolean.TRUE.equals(tecnico.getActivo())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "El perfil técnico no está activo");
        }
        LocalDate hoy = LocalDate.now();
        if (request.getValidoDesde().isBefore(hoy) || request.getValidoHasta().isBefore(request.getValidoDesde())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La vigencia de la promoción no es válida");
        }
        TecnicoPromocion promocion = TecnicoPromocion.builder()
                .tecnico(tecnico)
                .titulo(request.getTitulo().trim())
                .descripcion(request.getDescripcion().trim())
                .precioPromocional(request.getPrecioPromocional())
                .condiciones(limpiar(request.getCondiciones()))
                .validoDesde(request.getValidoDesde())
                .validoHasta(request.getValidoHasta())
                .estado("PENDIENTE")
                .createdAt(Instant.now())
                .build();
        return toResponse(promocionRepository.save(promocion));
    }

    @Transactional(readOnly = true)
    public List<PromocionResponse> listarPublicadas() {
        LocalDate hoy = LocalDate.now();
        return promocionRepository.findByEstadoOrderByCreatedAtDesc("APROBADA").stream()
                .filter(p -> !p.getValidoDesde().isAfter(hoy) && !p.getValidoHasta().isBefore(hoy))
                .map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public List<PromocionResponse> listarMias(Long authUserId) {
        Tecnico tecnico = tecnicoRepository.findByAuthUserId(authUserId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Perfil técnico no encontrado"));
        return promocionRepository.findByTecnicoIdOrderByCreatedAtDesc(tecnico.getId()).stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public List<PromocionResponse> listarAdmin(String estado) {
        List<TecnicoPromocion> promociones = estado == null || estado.isBlank()
                ? promocionRepository.findAllByOrderByCreatedAtDesc()
                : promocionRepository.findByEstadoOrderByCreatedAtDesc(estado.toUpperCase());
        return promociones.stream().map(this::toResponse).toList();
    }

    @Transactional
    public PromocionResponse revisar(Long id, boolean aprobar, RevisarPromocionRequest request) {
        TecnicoPromocion promocion = promocionRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Promoción no encontrada"));
        if (!"PENDIENTE".equals(promocion.getEstado())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "La promoción ya fue revisada");
        }
        promocion.setEstado(aprobar ? "APROBADA" : "RECHAZADA");
        promocion.setObservacionAdmin(request == null ? null : limpiar(request.getObservacion()));
        promocion.setReviewedAt(Instant.now());
        TecnicoPromocion saved = promocionRepository.save(promocion);
        if (aprobar) notificarClientes(saved);
        return toResponse(saved);
    }

    private void notificarClientes(TecnicoPromocion promocion) {
        try {
            for (Long authUserId : msUserClient.listarAuthUserIds()) {
                try {
                    msNotificationClient.crear(Map.of(
                            "authUserId", authUserId,
                            "destinatario", "cliente:" + authUserId,
                            "canal", "APP",
                            "tipo", "PROMOCION_TECNICO",
                            "titulo", promocion.getTitulo(),
                            "mensaje", promocion.getTecnico().getNombre() + " publicó una promoción por S/ " + promocion.getPrecioPromocional()
                    ));
                } catch (Exception ex) {
                    log.warn("No se pudo notificar la promoción {} al usuario {}", promocion.getId(), authUserId);
                }
            }
        } catch (Exception ex) {
            log.warn("La promoción {} fue aprobada, pero MS2 no permitió obtener los destinatarios", promocion.getId());
        }
    }

    private PromocionResponse toResponse(TecnicoPromocion p) {
        return PromocionResponse.builder()
                .id(p.getId()).tecnicoId(p.getTecnico().getId()).tecnicoNombre(p.getTecnico().getNombre())
                .titulo(p.getTitulo()).descripcion(p.getDescripcion()).precioPromocional(p.getPrecioPromocional())
                .condiciones(p.getCondiciones()).validoDesde(p.getValidoDesde()).validoHasta(p.getValidoHasta())
                .estado(p.getEstado()).observacionAdmin(p.getObservacionAdmin()).createdAt(p.getCreatedAt())
                .reviewedAt(p.getReviewedAt()).build();
    }

    private String limpiar(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
