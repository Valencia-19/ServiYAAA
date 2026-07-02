package com.upeu.technician.repository;

import com.upeu.technician.entity.PostulacionDocumento;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface PostulacionDocumentoRepository extends JpaRepository<PostulacionDocumento, Long> {
    List<PostulacionDocumento> findByPostulacion_Id(Long postulacionId);

    boolean existsByPostulacion_Id(Long postulacionId);

    Optional<PostulacionDocumento> findByArchivoUrl(String archivoUrl);

    List<PostulacionDocumento> findByPostulacion_IdAndTipoDocumento(Long postulacionId, String tipoDocumento);
}
