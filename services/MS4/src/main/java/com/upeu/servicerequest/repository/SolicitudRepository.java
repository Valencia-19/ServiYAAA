package com.upeu.servicerequest.repository;

import com.upeu.servicerequest.entity.SolicitudServicio;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface SolicitudRepository extends JpaRepository<SolicitudServicio, Long> {
    List<SolicitudServicio> findByClienteIdOrderByCreatedAtDesc(Long clienteId);

    List<SolicitudServicio> findByClienteAuthUserIdOrderByCreatedAtDesc(Long clienteAuthUserId);

    List<SolicitudServicio> findByRequiereCotizacionOrderByCreatedAtDesc(Boolean requiereCotizacion);
}
