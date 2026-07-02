package com.upeu.servicerequest.repository;

import com.upeu.servicerequest.entity.ServicioCatalogo;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ServicioCatalogoRepository extends JpaRepository<ServicioCatalogo, Long> {
    List<ServicioCatalogo> findByCategoriaIdAndActivoTrueOrderByNombreAsc(Long categoriaId);

    List<ServicioCatalogo> findByCategoriaIdOrderByNombreAsc(Long categoriaId);

    Optional<ServicioCatalogo> findByIdAndCategoriaId(Long id, Long categoriaId);

    Optional<ServicioCatalogo> findByCodigoIgnoreCase(String codigo);

    boolean existsByCodigoIgnoreCase(String codigo);
}