package com.upeu.servicerequest.repository;

import com.upeu.servicerequest.entity.CategoriaServicio;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface CategoriaServicioRepository extends JpaRepository<CategoriaServicio, Long> {
    @EntityGraph(attributePaths = "servicios")
    List<CategoriaServicio> findByActivoTrueOrderByNombreAsc();

    @EntityGraph(attributePaths = "servicios")
    List<CategoriaServicio> findAllByOrderByNombreAsc();

    @EntityGraph(attributePaths = "servicios")
    Optional<CategoriaServicio> findWithServiciosById(Long id);

    Optional<CategoriaServicio> findByCodigoIgnoreCase(String codigo);

    boolean existsByCodigoIgnoreCase(String codigo);
}
