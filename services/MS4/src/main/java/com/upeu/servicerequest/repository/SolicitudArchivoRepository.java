package com.upeu.servicerequest.repository;

import com.upeu.servicerequest.entity.SolicitudArchivo;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface SolicitudArchivoRepository extends JpaRepository<SolicitudArchivo, Long> {
    List<SolicitudArchivo> findBySolicitudIdOrderByCreatedAtAsc(Long solicitudId);
}
