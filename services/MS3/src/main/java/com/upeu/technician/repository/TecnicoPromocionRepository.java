package com.upeu.technician.repository;

import com.upeu.technician.entity.TecnicoPromocion;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface TecnicoPromocionRepository extends JpaRepository<TecnicoPromocion, Long> {
    List<TecnicoPromocion> findByTecnicoIdOrderByCreatedAtDesc(Long tecnicoId);
    List<TecnicoPromocion> findByEstadoOrderByCreatedAtDesc(String estado);
    List<TecnicoPromocion> findAllByOrderByCreatedAtDesc();
}
