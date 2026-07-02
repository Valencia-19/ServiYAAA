package com.upeu.technician.repository;

import com.upeu.technician.entity.TecnicoDisponibilidad;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface TecnicoDisponibilidadRepository extends JpaRepository<TecnicoDisponibilidad, Long> {
    List<TecnicoDisponibilidad> findByTecnico_Id(Long tecnicoId);
}
