package com.upeu.technician.service;

import com.upeu.technician.dto.request.CrearEspecialidadRequest;
import com.upeu.technician.dto.response.EspecialidadResponse;
import com.upeu.technician.entity.Tecnico;
import com.upeu.technician.entity.TecnicoEspecialidad;
import com.upeu.technician.repository.TecnicoEspecialidadRepository;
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
public class EspecialidadService {

    private final TecnicoEspecialidadRepository especialidadRepository;
    private final TecnicoRepository tecnicoRepository;

    @Transactional
    public EspecialidadResponse agregar(Long tecnicoId, Long authUserId, boolean esAdmin, @Valid CrearEspecialidadRequest request) {
        Tecnico tecnico = obtenerPropio(tecnicoId, authUserId, esAdmin);
        TecnicoEspecialidad especialidad = TecnicoEspecialidad.builder()
                .tecnico(tecnico)
                .categoriaCodigo(request.getCategoriaCodigo())
                .servicioCodigo(request.getServicioCodigo())
                .experienciaAnios(request.getExperienciaAnios())
                .modalidadPrecio(request.getModalidadPrecio() == null || request.getModalidadPrecio().isBlank()
                        ? "FIJO" : request.getModalidadPrecio().trim().toUpperCase())
                .precioDesde(request.getPrecioDesde())
                .tarifaVisita(request.getTarifaVisita())
                .activo(true)
                .createdAt(Instant.now())
                .build();
        return toResponse(especialidadRepository.save(especialidad));
    }

    @Transactional(readOnly = true)
    public List<EspecialidadResponse> listar(Long tecnicoId) {
        return especialidadRepository.findByTecnico_Id(tecnicoId).stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public void eliminar(Long tecnicoId, Long especialidadId, Long authUserId, boolean esAdmin) {
        obtenerPropio(tecnicoId, authUserId, esAdmin);
        TecnicoEspecialidad especialidad = especialidadRepository.findById(especialidadId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Especialidad no encontrada"));
        if (!especialidad.getTecnico().getId().equals(tecnicoId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Especialidad no encontrada");
        }
        especialidadRepository.delete(especialidad);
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

    private EspecialidadResponse toResponse(TecnicoEspecialidad e) {
        return EspecialidadResponse.builder()
                .id(e.getId())
                .tecnicoId(e.getTecnico().getId())
                .categoriaCodigo(e.getCategoriaCodigo())
                .servicioCodigo(e.getServicioCodigo())
                .experienciaAnios(e.getExperienciaAnios())
                .modalidadPrecio(e.getModalidadPrecio())
                .precioDesde(e.getPrecioDesde())
                .tarifaVisita(e.getTarifaVisita())
                .activo(e.getActivo())
                .createdAt(e.getCreatedAt())
                .build();
    }
}
