package com.upeu.assignment.mapper;

import com.upeu.assignment.dto.AsignacionResponse;
import com.upeu.assignment.entity.Asignacion;
import org.springframework.stereotype.Component;

@Component
public class AsignacionMapper {

    public AsignacionResponse toResponse(Asignacion asignacion) {
        if (asignacion == null) {
            return null;
        }
        return AsignacionResponse.builder()
                .id(asignacion.getId())
                .solicitudId(asignacion.getSolicitudId())
                .tecnicoId(asignacion.getTecnicoId())
                .estado(asignacion.getEstado())
                .rankingTecnico(asignacion.getCalificacionTecnicoSnapshot())
                .distanciaKm(asignacion.getDistanciaKmAceptada())
                .fechaAsignacion(asignacion.getFechaAsignacion() != null ? java.time.LocalDateTime.ofInstant(asignacion.getFechaAsignacion(), java.time.ZoneId.systemDefault()) : null)
                .build();
    }

    public com.upeu.assignment.dto.AsignacionOfertaResponse toOfertaResponse(com.upeu.assignment.entity.AsignacionOferta oferta) {
        if (oferta == null) {
            return null;
        }
        return com.upeu.assignment.dto.AsignacionOfertaResponse.builder()
                .id(oferta.getId())
                .solicitudId(oferta.getSolicitudId())
                .tecnicoId(oferta.getTecnicoId())
                .estado(oferta.getEstado())
                .enviadaAt(oferta.getEnviadaAt())
                .respondidaAt(oferta.getRespondidaAt())
                .build();
    }
}
