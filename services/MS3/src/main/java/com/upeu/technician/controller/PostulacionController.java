package com.upeu.technician.controller;

import com.upeu.technician.dto.request.PostularTecnicoRequest;
import com.upeu.technician.dto.request.RevisarPostulacionRequest;
import com.upeu.technician.dto.request.SubirDocumentoRequest;
import com.upeu.technician.dto.response.PostulacionDocumentoResponse;
import com.upeu.technician.dto.response.PostulacionResponse;
import com.upeu.technician.service.PostulacionService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequestMapping({"/api/v1/tecnicos/postulaciones", "/tecnicos/postulaciones"})
@RequiredArgsConstructor
public class PostulacionController {

    private final PostulacionService postulacionService;

    /** El CLIENTE se postula como tecnico. */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public PostulacionResponse postular(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody PostularTecnicoRequest request) {
        return postulacionService.postular(uid(jwt), clienteId(jwt), request);
    }

    /** El CLIENTE sube un documento de respaldo (titulo, DNI, certificados, etc.). */
    @PostMapping("/{postulacionId}/documentos")
    @ResponseStatus(HttpStatus.CREATED)
    public PostulacionDocumentoResponse subirDocumento(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable Long postulacionId,
            @Valid @RequestBody SubirDocumentoRequest request
    ) {
        return postulacionService.subirDocumento(postulacionId, uid(jwt), request);
    }

    /** El CLIENTE sube un documento desde su computadora. */
    @PostMapping(value = "/{postulacionId}/documentos/archivo", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public PostulacionDocumentoResponse subirDocumentoArchivo(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable Long postulacionId,
            @RequestParam String tipoDocumento,
            @RequestParam MultipartFile archivo,
            @RequestParam(required = false) String observacion
    ) {
        return postulacionService.subirDocumentoArchivo(postulacionId, uid(jwt), tipoDocumento, archivo, observacion);
    }

    @DeleteMapping("/{postulacionId}/documentos/{documentoId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void eliminarDocumento(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable Long postulacionId,
            @PathVariable Long documentoId
    ) {
        postulacionService.eliminarDocumento(postulacionId, documentoId, uid(jwt));
    }

    /** El dueno de la postulacion o un admin descarga el documento guardado en MS3. */
    @GetMapping("/documentos/archivo/{fileName:.+}")
    public ResponseEntity<Resource> descargarDocumento(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable String fileName
    ) {
        PostulacionService.ArchivoPostulacion archivo = postulacionService.descargarDocumento(fileName, uid(jwt), esAdmin(jwt));
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(archivo.contentType()))
                .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"" + archivo.fileName() + "\"")
                .body(archivo.resource());
    }

    /** El usuario ve el historial/estado de sus propias postulaciones. */
    @GetMapping("/mias")
    public List<PostulacionResponse> misPostulaciones(@AuthenticationPrincipal Jwt jwt) {
        return postulacionService.misPostulaciones(uid(jwt));
    }

    /** Ver el detalle de una postulacion: el dueno o un admin. */
    @GetMapping("/{postulacionId}")
    public PostulacionResponse obtener(@AuthenticationPrincipal Jwt jwt, @PathVariable Long postulacionId) {
        return postulacionService.obtener(postulacionId, uid(jwt), esAdmin(jwt));
    }

    /** Panel admin: lista postulaciones por estado (por defecto PENDIENTE). */
    @GetMapping
    public List<PostulacionResponse> listar(@RequestParam(required = false) String estado) {
        return postulacionService.listarPorEstado(estado);
    }

    /** Panel admin: aprueba la postulacion, crea el perfil tecnico y asigna el rol TECNICO en MS1. */
    @PutMapping("/{postulacionId}/aprobar")
    public PostulacionResponse aprobar(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable Long postulacionId,
            @Valid @RequestBody(required = false) RevisarPostulacionRequest request
    ) {
        return postulacionService.aprobar(postulacionId, uid(jwt), request);
    }

    /** Panel admin: rechaza la postulacion con una observacion. */
    @PutMapping("/{postulacionId}/rechazar")
    public PostulacionResponse rechazar(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable Long postulacionId,
            @Valid @RequestBody(required = false) RevisarPostulacionRequest request
    ) {
        return postulacionService.rechazar(postulacionId, uid(jwt), request);
    }

    private Long uid(Jwt jwt) {
        Object uid = jwt.getClaim("uid");
        return uid == null ? null : Long.valueOf(uid.toString());
    }

    private Long clienteId(Jwt jwt) {
        // MS3 no tiene FK fisica hacia MS2; este campo queda como referencia logica
        // y se completa mas adelante si el frontend lo envia o si se integra MS2.
        return null;
    }

    private boolean esAdmin(Jwt jwt) {
        Object roles = jwt.getClaim("roles");
        return roles instanceof List<?> lista && lista.contains("ADMIN");
    }
}
