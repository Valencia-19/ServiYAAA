package com.upeu.payment.repository;

import com.upeu.payment.entity.Cotizacion;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface CotizacionRepository extends JpaRepository<Cotizacion, Long> {
    Optional<Cotizacion> findTopBySolicitudIdOrderByVersionDesc(Long solicitudId);

    List<Cotizacion> findBySolicitudIdOrderByVersionDesc(Long solicitudId);

    List<Cotizacion> findByClienteAuthUserIdOrderByCreatedAtDesc(Long clienteAuthUserId);
}
