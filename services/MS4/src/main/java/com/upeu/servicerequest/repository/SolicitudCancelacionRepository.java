package com.upeu.servicerequest.repository;

import com.upeu.servicerequest.entity.SolicitudCancelacion;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface SolicitudCancelacionRepository extends JpaRepository<SolicitudCancelacion, Long> {
    Optional<SolicitudCancelacion> findBySolicitudId(Long solicitudId);
}
