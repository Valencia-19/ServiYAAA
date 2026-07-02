package com.upeu.assignment.repository;

import com.upeu.assignment.entity.Asignacion;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface AsignacionRepository extends JpaRepository<Asignacion, Long> {

    boolean existsBySolicitudId(Long solicitudId);

    Optional<Asignacion> findBySolicitudId(Long solicitudId);

    List<Asignacion> findByTecnicoIdOrderByFechaAsignacionDesc(Long tecnicoId);

    boolean existsByTecnicoIdAndFechaProgramadaSnapshotAndEstadoIn(
            Long tecnicoId, java.time.Instant fechaProgramadaSnapshot, java.util.Collection<String> estados);
}
