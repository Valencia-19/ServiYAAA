package com.upeu.payment.repository;

import com.upeu.payment.entity.CuentaDesembolso;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface CuentaDesembolsoRepository extends JpaRepository<CuentaDesembolso, Long> {
    Optional<CuentaDesembolso> findByTecnicoId(Long tecnicoId);
    Optional<CuentaDesembolso> findByTecnicoAuthUserId(Long tecnicoAuthUserId);
}
