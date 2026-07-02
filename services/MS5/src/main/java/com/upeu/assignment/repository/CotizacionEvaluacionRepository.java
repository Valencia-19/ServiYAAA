package com.upeu.assignment.repository;

import com.upeu.assignment.entity.CotizacionEvaluacion;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface CotizacionEvaluacionRepository extends JpaRepository<CotizacionEvaluacion, Long> {
    List<CotizacionEvaluacion> findBySolicitudIdOrderByEnviadaAtDesc(Long solicitudId);
    List<CotizacionEvaluacion> findByTecnicoIdOrderByEnviadaAtDesc(Long tecnicoId);
    boolean existsBySolicitudIdAndEstado(Long solicitudId, String estado);
}
