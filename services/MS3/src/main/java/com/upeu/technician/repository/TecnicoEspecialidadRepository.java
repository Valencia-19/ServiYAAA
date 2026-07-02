package com.upeu.technician.repository;

import com.upeu.technician.entity.TecnicoEspecialidad;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface TecnicoEspecialidadRepository extends JpaRepository<TecnicoEspecialidad, Long> {
    List<TecnicoEspecialidad> findByTecnico_Id(Long tecnicoId);
}
