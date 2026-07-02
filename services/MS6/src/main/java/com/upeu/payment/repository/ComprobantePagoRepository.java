package com.upeu.payment.repository;

import com.upeu.payment.entity.ComprobantePago;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface ComprobantePagoRepository extends JpaRepository<ComprobantePago, Long> {
    Optional<ComprobantePago> findByPagoId(Long pagoId);

    boolean existsByPagoId(Long pagoId);
}
