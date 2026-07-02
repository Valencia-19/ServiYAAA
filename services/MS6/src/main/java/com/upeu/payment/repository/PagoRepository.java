package com.upeu.payment.repository;

import com.upeu.payment.entity.Pago;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.Collection;

public interface PagoRepository extends JpaRepository<Pago, Long> {
    List<Pago> findBySolicitudId(Long solicitudId);

    List<Pago> findByClienteId(Long clienteId);

    List<Pago> findByTecnicoId(Long tecnicoId);

    List<Pago> findByEstadoIgnoreCase(String estado);

    List<Pago> findByClienteAuthUserId(Long clienteAuthUserId);

    List<Pago> findByTecnicoAuthUserIdOrderByCreatedAtDesc(Long tecnicoAuthUserId);

    List<Pago> findByEstadoInOrderByClienteConfirmoAtAsc(Collection<String> estados);

    Optional<Pago> findByIdempotencyKey(String idempotencyKey);

    boolean existsBySolicitudIdAndTipoPagoAndEstadoIn(
            Long solicitudId, String tipoPago, Collection<String> estados);
}
