package com.upeu.technician.service;

import com.upeu.technician.client.MsAuthClient;
import com.upeu.technician.dto.AssignRoleRequest;
import com.upeu.technician.dto.request.PostularTecnicoRequest;
import com.upeu.technician.dto.request.RevisarPostulacionRequest;
import com.upeu.technician.dto.request.SubirDocumentoRequest;
import com.upeu.technician.dto.response.PostulacionDocumentoResponse;
import com.upeu.technician.dto.response.PostulacionResponse;
import com.upeu.technician.entity.PostulacionDocumento;
import com.upeu.technician.entity.PostulacionTecnico;
import com.upeu.technician.entity.Tecnico;
import com.upeu.technician.repository.PostulacionDocumentoRepository;
import com.upeu.technician.repository.PostulacionTecnicoRepository;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.net.MalformedURLException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Service
@Slf4j
@RequiredArgsConstructor
public class PostulacionService {
    private static final long MAX_DOCUMENTO_BYTES = 10L * 1024L * 1024L;
    private static final Set<String> TIPOS_PERMITIDOS = Set.of(
            "application/pdf",
            "image/jpeg",
            "image/png",
            "image/webp"
    );

    private final PostulacionTecnicoRepository postulacionRepository;
    private final PostulacionDocumentoRepository documentoRepository;
    private final TecnicoService tecnicoService;
    private final MsAuthClient msAuthClient;

    @Value("${serviya.files.upload-dir:uploads/ms3-postulaciones}")
    private String uploadDir;

    @Transactional
    public PostulacionResponse postular(Long authUserId, Long clienteId, @Valid PostularTecnicoRequest request) {
        if (postulacionRepository.existsByAuthUserIdAndEstado(authUserId, PostulacionTecnico.PENDIENTE)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Ya tienes una postulacion PENDIENTE en revision");
        }

        PostulacionTecnico postulacion = PostulacionTecnico.builder()
                .authUserId(authUserId)
                .clienteId(clienteId)
                .nombrePublico(request.getNombrePublico())
                .telefonoTrabajo(request.getTelefonoTrabajo())
                .nombreComercial(request.getNombreComercial())
                .experienciaAnios(request.getExperienciaAnios())
                .descripcionExperiencia(request.getDescripcionExperiencia())
                .estado(PostulacionTecnico.PENDIENTE)
                .fechaPostulacion(Instant.now())
                .build();

        return toResponse(postulacionRepository.save(postulacion));
    }

    @Transactional
    public PostulacionDocumentoResponse subirDocumento(Long postulacionId, Long authUserId, @Valid SubirDocumentoRequest request) {
        PostulacionTecnico postulacion = obtenerPropia(postulacionId, authUserId);

        if (!permiteActualizarDocumentos(postulacion)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "No se pueden subir documentos a una postulacion en estado " + postulacion.getEstado());
        }

        eliminarDocumentosDelTipo(postulacionId, request.getTipoDocumento());
        PostulacionDocumento doc = PostulacionDocumento.builder()
                .postulacion(postulacion)
                .tipoDocumento(request.getTipoDocumento())
                .archivoUrl(request.getArchivoUrl())
                .estado("PENDIENTE")
                .observacion(request.getObservacion())
                .createdAt(Instant.now())
                .build();

        return toDocResponse(documentoRepository.save(doc));
    }

    @Transactional
    public void eliminarDocumento(Long postulacionId, Long documentoId, Long authUserId) {
        PostulacionTecnico postulacion = obtenerPropia(postulacionId, authUserId);
        if (!permiteActualizarDocumentos(postulacion)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "No se pueden eliminar documentos de una postulacion en estado " + postulacion.getEstado());
        }
        PostulacionDocumento documento = documentoRepository.findById(documentoId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Documento no encontrado"));
        if (!documento.getPostulacion().getId().equals(postulacionId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "El documento no pertenece a esta postulacion");
        }
        eliminarArchivoFisico(documento.getArchivoUrl());
        documentoRepository.delete(documento);
    }

    @Transactional
    public PostulacionDocumentoResponse subirDocumentoArchivo(
            Long postulacionId,
            Long authUserId,
            String tipoDocumento,
            MultipartFile archivo,
            String observacion
    ) {
        if (tipoDocumento == null || tipoDocumento.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El tipo de documento es obligatorio");
        }
        if (archivo == null || archivo.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Selecciona un archivo para subir");
        }
        if (archivo.getSize() > MAX_DOCUMENTO_BYTES) {
            throw new ResponseStatusException(HttpStatus.PAYLOAD_TOO_LARGE, "El archivo no debe superar 10 MB");
        }
        String contentType = archivo.getContentType();
        if (contentType == null || !TIPOS_PERMITIDOS.contains(contentType)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Solo se permiten archivos PDF, JPG, PNG o WEBP");
        }

        PostulacionTecnico postulacion = obtenerPropia(postulacionId, authUserId);
        if (!permiteActualizarDocumentos(postulacion)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "No se pueden subir documentos a una postulacion en estado " + postulacion.getEstado());
        }

        String originalName = StringUtils.cleanPath(
                archivo.getOriginalFilename() == null ? "documento" : archivo.getOriginalFilename()
        );
        String safeName = originalName.replaceAll("[^a-zA-Z0-9._-]", "_");
        String fileName = "postulacion-" + postulacionId + "-" + Instant.now().toEpochMilli()
                + "-" + UUID.randomUUID() + "-" + safeName;

        Path uploadsPath = uploadsPath();
        Path target = uploadsPath.resolve(fileName).normalize();
        if (!target.startsWith(uploadsPath)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Nombre de archivo invalido");
        }

        try {
            Files.createDirectories(uploadsPath);
            Files.copy(archivo.getInputStream(), target, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException ex) {
            log.error("No se pudo guardar documento de postulacion {}", postulacionId, ex);
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "No se pudo guardar el archivo");
        }

        String archivoUrl = "/api/v1/tecnicos/postulaciones/documentos/archivo/" + fileName;
        SubirDocumentoRequest request = new SubirDocumentoRequest(tipoDocumento, archivoUrl, observacion);
        return subirDocumento(postulacionId, authUserId, request);
    }

    @Transactional(readOnly = true)
    public ArchivoPostulacion descargarDocumento(String fileName, Long authUserId, boolean esAdmin) {
        String cleanName = StringUtils.cleanPath(fileName);
        String archivoUrl = "/api/v1/tecnicos/postulaciones/documentos/archivo/" + cleanName;
        PostulacionDocumento documento = documentoRepository.findByArchivoUrl(archivoUrl)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Documento no encontrado"));
        if (!esAdmin && !documento.getPostulacion().getAuthUserId().equals(authUserId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "No puedes ver documentos de otro usuario");
        }

        Path file = uploadsPath().resolve(cleanName).normalize();
        if (!file.startsWith(uploadsPath())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Nombre de archivo invalido");
        }

        try {
            Resource resource = new UrlResource(file.toUri());
            if (!resource.exists() || !resource.isReadable()) {
                throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Archivo no encontrado en almacenamiento");
            }
            String contentType = Files.probeContentType(file);
            return new ArchivoPostulacion(resource, contentType == null ? "application/octet-stream" : contentType, cleanName);
        } catch (MalformedURLException ex) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Ruta de archivo invalida");
        } catch (IOException ex) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "No se pudo leer el archivo");
        }
    }

    @Transactional(readOnly = true)
    public List<PostulacionResponse> misPostulaciones(Long authUserId) {
        return postulacionRepository.findByAuthUserIdOrderByFechaPostulacionDesc(authUserId).stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public PostulacionResponse obtener(Long postulacionId, Long authUserId, boolean esAdmin) {
        PostulacionTecnico postulacion = postulacionRepository.findById(postulacionId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Postulacion no encontrada"));
        if (!esAdmin && !postulacion.getAuthUserId().equals(authUserId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "No puedes ver postulaciones de otro usuario");
        }
        return toResponse(postulacion);
    }

    @Transactional(readOnly = true)
    public List<PostulacionResponse> listarPorEstado(String estado) {
        String filtro = (estado == null || estado.isBlank()) ? PostulacionTecnico.PENDIENTE : estado.toUpperCase();
        return postulacionRepository.findByEstadoOrderByFechaPostulacionAsc(filtro).stream()
                .map(this::toResponse)
                .toList();
    }

    /**
     * Aprueba la postulacion: marca APROBADA, crea/activa el perfil en `tecnicos`
     * y llama a MS1 para que el usuario gane el rol TECNICO (conservando CLIENTE).
     * La llamada a MS1 es idempotente. La transaccion protege los cambios locales de
     * MS3, pero no pretende ser una transaccion distribuida entre dos bases de datos.
     */
    @Transactional
    public PostulacionResponse aprobar(Long postulacionId, Long adminAuthUserId, @Valid RevisarPostulacionRequest request) {
        PostulacionTecnico postulacion = postulacionRepository.findByIdForUpdate(postulacionId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Postulacion no encontrada"));

        if (!PostulacionTecnico.PENDIENTE.equals(postulacion.getEstado())
                && !PostulacionTecnico.OBSERVADA.equals(postulacion.getEstado())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Solo se pueden aprobar postulaciones PENDIENTE u OBSERVADA");
        }
        if (!documentoRepository.existsByPostulacion_Id(postulacionId)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "La postulacion debe tener al menos un documento antes de ser aprobada");
        }

        String email;
        try {
            email = resolverEmail(postulacion.getAuthUserId());
        } catch (Exception ex) {
            log.error("No se pudo obtener el email desde MS1 para authUserId={}", postulacion.getAuthUserId(), ex);
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,
                    "No se pudo consultar el usuario en Auth. Intenta nuevamente.");
        }

        Tecnico tecnico = tecnicoService.crearOActivarDesdePostulacion(
                postulacion.getAuthUserId(),
                postulacion.getClienteId(),
                postulacion.getId(),
                postulacion.getNombrePublico(),
                email,
                postulacion.getTelefonoTrabajo(),
                postulacion.getDescripcionExperiencia()
        );

        try {
            msAuthClient.asignarRol(postulacion.getAuthUserId(), new AssignRoleRequest("TECNICO"));
        } catch (Exception ex) {
            log.error("No se pudo asignar el rol TECNICO en MS1 para authUserId={}", postulacion.getAuthUserId(), ex);
            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "No se pudo notificar a Auth para asignar el rol TECNICO. La aprobacion fue revertida, intenta nuevamente."
            );
        }

        postulacion.setEstado(PostulacionTecnico.APROBADA);
        postulacion.setObservacionAdmin(request == null ? null : request.getObservacion());
        postulacion.setRevisadoPorAuthUserId(adminAuthUserId);
        postulacion.setFechaRevision(Instant.now());

        log.info("Postulacion {} aprobada. Tecnico id={} activado, rol TECNICO asignado en MS1.", postulacionId, tecnico.getId());
        return toResponse(postulacionRepository.save(postulacion));
    }

    @Transactional
    public PostulacionResponse rechazar(Long postulacionId, Long adminAuthUserId, @Valid RevisarPostulacionRequest request) {
        PostulacionTecnico postulacion = postulacionRepository.findByIdForUpdate(postulacionId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Postulacion no encontrada"));

        if (!PostulacionTecnico.PENDIENTE.equals(postulacion.getEstado())
                && !PostulacionTecnico.OBSERVADA.equals(postulacion.getEstado())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Solo se pueden rechazar postulaciones PENDIENTE u OBSERVADA");
        }

        postulacion.setEstado(PostulacionTecnico.RECHAZADA);
        postulacion.setObservacionAdmin(request == null ? null : request.getObservacion());
        postulacion.setRevisadoPorAuthUserId(adminAuthUserId);
        postulacion.setFechaRevision(Instant.now());

        return toResponse(postulacionRepository.save(postulacion));
    }

    private PostulacionTecnico obtenerPropia(Long postulacionId, Long authUserId) {
        PostulacionTecnico postulacion = postulacionRepository.findById(postulacionId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Postulacion no encontrada"));
        if (!postulacion.getAuthUserId().equals(authUserId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "No puedes modificar la postulacion de otro usuario");
        }
        return postulacion;
    }

    private boolean permiteActualizarDocumentos(PostulacionTecnico postulacion) {
        return PostulacionTecnico.PENDIENTE.equals(postulacion.getEstado())
                || PostulacionTecnico.OBSERVADA.equals(postulacion.getEstado())
                || PostulacionTecnico.APROBADA.equals(postulacion.getEstado());
    }

    private Path uploadsPath() {
        return Paths.get(uploadDir).toAbsolutePath().normalize();
    }

    private void eliminarDocumentosDelTipo(Long postulacionId, String tipoDocumento) {
        List<PostulacionDocumento> anteriores = documentoRepository
                .findByPostulacion_IdAndTipoDocumento(postulacionId, tipoDocumento);
        anteriores.forEach(doc -> eliminarArchivoFisico(doc.getArchivoUrl()));
        documentoRepository.deleteAll(anteriores);
    }

    private void eliminarArchivoFisico(String archivoUrl) {
        String prefix = "/api/v1/tecnicos/postulaciones/documentos/archivo/";
        if (archivoUrl == null || !archivoUrl.startsWith(prefix)) return;
        Path file = uploadsPath().resolve(archivoUrl.substring(prefix.length())).normalize();
        if (!file.startsWith(uploadsPath())) return;
        try {
            Files.deleteIfExists(file);
        } catch (IOException ex) {
            log.warn("No se pudo eliminar el archivo {}", file, ex);
        }
    }

    /**
     * MS3 no almacena el email del usuario (vive en MS1). Se consulta el endpoint
     * interno de MS1 al momento de aprobar. Si MS1 no responde, se aborta la
     * aprobacion completa (ver bloque try/catch en aprobar()).
     */
    private String resolverEmail(Long authUserId) {
        Object email = msAuthClient.obtenerUsuario(authUserId).get("email");
        if (email == null) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "MS1 no devolvio el email del usuario " + authUserId);
        }
        return email.toString();
    }

    private PostulacionResponse toResponse(PostulacionTecnico p) {
        List<PostulacionDocumentoResponse> docs = p.getDocumentos() == null
                ? List.of()
                : p.getDocumentos().stream().map(this::toDocResponse).toList();
        return PostulacionResponse.builder()
                .id(p.getId())
                .authUserId(p.getAuthUserId())
                .clienteId(p.getClienteId())
                .nombrePublico(p.getNombrePublico())
                .telefonoTrabajo(p.getTelefonoTrabajo())
                .nombreComercial(p.getNombreComercial())
                .experienciaAnios(p.getExperienciaAnios())
                .descripcionExperiencia(p.getDescripcionExperiencia())
                .estado(p.getEstado())
                .observacionAdmin(p.getObservacionAdmin())
                .revisadoPorAuthUserId(p.getRevisadoPorAuthUserId())
                .fechaPostulacion(p.getFechaPostulacion())
                .fechaRevision(p.getFechaRevision())
                .documentos(docs)
                .build();
    }

    private PostulacionDocumentoResponse toDocResponse(PostulacionDocumento d) {
        return PostulacionDocumentoResponse.builder()
                .id(d.getId())
                .postulacionId(d.getPostulacion().getId())
                .tipoDocumento(d.getTipoDocumento())
                .archivoUrl(d.getArchivoUrl())
                .estado(d.getEstado())
                .observacion(d.getObservacion())
                .createdAt(d.getCreatedAt())
                .build();
    }

    public record ArchivoPostulacion(Resource resource, String contentType, String fileName) {
    }
}
