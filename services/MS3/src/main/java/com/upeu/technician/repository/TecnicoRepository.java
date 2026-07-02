package com.upeu.technician.repository;

import com.upeu.technician.entity.Tecnico;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface TecnicoRepository extends JpaRepository<Tecnico, Long> {
    List<Tecnico> findByActivoTrue();

    Optional<Tecnico> findByAuthUserId(Long authUserId);

    long countByActivoTrue();

    long countByActivoFalse();

    long countByEstado(String estado);
}
