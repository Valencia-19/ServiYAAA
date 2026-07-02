package com.upeu.technician.service;

import com.upeu.technician.dto.request.CrearDisponibilidadRequest;
import com.upeu.technician.dto.response.DisponibilidadResponse;
import com.upeu.technician.entity.Tecnico;
import com.upeu.technician.entity.TecnicoDisponibilidad;
import com.upeu.technician.repository.TecnicoDisponibilidadRepository;
import com.upeu.technician.repository.TecnicoRepository;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.List;

@Service
@RequiredArgsConstructor
public class DisponibilidadService {

    private final TecnicoDisponibilidadRepository disponibilidadRepository;
    private final TecnicoRepository tecnicoRepository;

    @Transactional
    public DisponibilidadResponse agregar(Long tecnicoId, Long authUserId, boolean esAdmin, @Valid CrearDisponibilidadRequest request) {
        Tecnico tecnico = obtenerPropio(tecnicoId, authUserId, esAdmin);
        if (request.getHoraInicio().isAfter(request.getHoraFin()) || request.getHoraInicio().equals(request.getHoraFin())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La hora de inicio debe ser anterior a la hora de fin");
        }
        TecnicoDisponibilidad disponibilidad = TecnicoDisponibilidad.builder()
                .tecnico(tecnico)
                .diaSemana(request.getDiaSemana())
                .horaInicio(request.getHoraInicio())
                .horaFin(request.getHoraFin())
                .activo(true)
                .createdAt(Instant.now())
                .build();
        return toResponse(disponibilidadRepository.save(disponibilidad));
    }

    @Transactional(readOnly = true)
    public List<DisponibilidadResponse> listar(Long tecnicoId) {
        return disponibilidadRepository.findByTecnico_Id(tecnicoId).stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public void eliminar(Long tecnicoId, Long disponibilidadId, Long authUserId, boolean esAdmin) {
        obtenerPropio(tecnicoId, authUserId, esAdmin);
        TecnicoDisponibilidad disponibilidad = disponibilidadRepository.findById(disponibilidadId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Disponibilidad no encontrada"));
        if (!disponibilidad.getTecnico().getId().equals(tecnicoId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Disponibilidad no encontrada");
        }
        disponibilidadRepository.delete(disponibilidad);
    }

    private Tecnico obtenerPropio(Long tecnicoId, Long authUserId, boolean esAdmin) {
        Tecnico tecnico = tecnicoRepository.findById(tecnicoId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Tecnico no encontrado"));
        if (!esAdmin && Boolean.FALSE.equals(tecnico.getActivo())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "Tu funcionalidad de tecnico esta deshabilitada por un administrador");
        }
        if (!esAdmin && (tecnico.getAuthUserId() == null || !tecnico.getAuthUserId().equals(authUserId))) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "No puedes modificar el perfil de otro tecnico");
        }
        return tecnico;
    }

    private DisponibilidadResponse toResponse(TecnicoDisponibilidad d) {
        return DisponibilidadResponse.builder()
                .id(d.getId())
                .tecnicoId(d.getTecnico().getId())
                .diaSemana(d.getDiaSemana())
                .horaInicio(d.getHoraInicio())
                .horaFin(d.getHoraFin())
                .activo(d.getActivo())
                .createdAt(d.getCreatedAt())
                .build();
    }
}
