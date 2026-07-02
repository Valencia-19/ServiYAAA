package com.upeu.assignment.repository;

import com.upeu.assignment.entity.TecnicoReporte;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface TecnicoReporteRepository extends JpaRepository<TecnicoReporte, Long> {
    List<TecnicoReporte> findAllByOrderByCreatedAtDesc();
}
