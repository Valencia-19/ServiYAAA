package com.upeu.assignment.repository;

import com.upeu.assignment.entity.AsignacionOferta;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AsignacionOfertaRepository extends JpaRepository<AsignacionOferta, Long> {

    List<AsignacionOferta> findByTecnicoIdOrderByEnviadaAtDesc(Long tecnicoId);
}
