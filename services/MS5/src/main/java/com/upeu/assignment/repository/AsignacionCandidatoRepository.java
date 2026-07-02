package com.upeu.assignment.repository;

import com.upeu.assignment.entity.AsignacionCandidato;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface AsignacionCandidatoRepository extends JpaRepository<AsignacionCandidato, Long> {
    Optional<AsignacionCandidato> findFirstByBusqueda_SolicitudIdAndTecnicoId(Long solicitudId, Long tecnicoId);
}
