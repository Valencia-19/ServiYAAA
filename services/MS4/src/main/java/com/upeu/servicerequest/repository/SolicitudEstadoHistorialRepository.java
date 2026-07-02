package com.upeu.servicerequest.repository;

import com.upeu.servicerequest.entity.SolicitudEstadoHistorial;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface SolicitudEstadoHistorialRepository extends JpaRepository<SolicitudEstadoHistorial, Long> {
    List<SolicitudEstadoHistorial> findBySolicitudIdOrderByCreatedAtAsc(Long solicitudId);
}
