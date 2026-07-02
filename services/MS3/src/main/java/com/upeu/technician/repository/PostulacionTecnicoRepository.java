package com.upeu.technician.repository;

import com.upeu.technician.entity.PostulacionTecnico;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface PostulacionTecnicoRepository extends JpaRepository<PostulacionTecnico, Long> {
    List<PostulacionTecnico> findByAuthUserIdOrderByFechaPostulacionDesc(Long authUserId);

    Optional<PostulacionTecnico> findFirstByAuthUserIdAndEstadoOrderByFechaPostulacionDesc(Long authUserId, String estado);

    List<PostulacionTecnico> findByEstadoOrderByFechaPostulacionAsc(String estado);

    boolean existsByAuthUserIdAndEstado(Long authUserId, String estado);

    long countByEstado(String estado);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from PostulacionTecnico p where p.id = :id")
    Optional<PostulacionTecnico> findByIdForUpdate(@Param("id") Long id);
}
