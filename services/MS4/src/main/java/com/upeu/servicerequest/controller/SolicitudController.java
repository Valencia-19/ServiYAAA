package com.upeu.servicerequest.controller;

import com.upeu.servicerequest.dto.request.ActualizarEstadoSolicitudRequest;
import com.upeu.servicerequest.dto.request.CancelarSolicitudRequest;
import com.upeu.servicerequest.dto.request.CrearSolicitudArchivoRequest;
import com.upeu.servicerequest.dto.request.CrearSolicitudRequest;
import com.upeu.servicerequest.dto.response.SolicitudArchivoResponse;
import com.upeu.servicerequest.dto.response.SolicitudEstadoHistorialResponse;
import com.upeu.servicerequest.dto.response.SolicitudResponse;
import com.upeu.servicerequest.service.SolicitudService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.core.io.Resource;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/v1/solicitudes")
@RequiredArgsConstructor
@Slf4j
public class SolicitudController {
    private final SolicitudService solicitudService;

    @GetMapping
    public ResponseEntity<?> listar(
            @RequestParam(required = false) Long clienteId,
            @RequestParam(required = false) Boolean requiereCotizacion
    ) {
        if (clienteId == null) {
            return ResponseEntity.ok().body(solicitudService.listarRecientesPorCotizacion(requiereCotizacion));
        }
        return ResponseEntity.ok().body(solicitudService.listarPorCliente(clienteId));
    }

    @PostMapping
    public ResponseEntity<SolicitudResponse> crear(@Valid @RequestBody CrearSolicitudRequest request) {
        log.info("Creando solicitud para clienteId={}", request.getClienteId());
        return ResponseEntity.status(HttpStatus.CREATED).body(solicitudService.crear(request));
    }

    @GetMapping("/{id}")
    public SolicitudResponse obtener(@PathVariable Long id) {
        log.info("Consultando solicitud id={}", id);
        return solicitudService.obtener(id);
    }

    @PutMapping("/{solicitudId}/estado")
    public ResponseEntity<Void> actualizarEstado(
            @PathVariable Long solicitudId,
            @Valid @RequestBody ActualizarEstadoSolicitudRequest request
    ) {
        log.info("Actualizando estado de solicitud id={} a estado={}", solicitudId, request.getEstado());
        solicitudService.actualizarEstado(solicitudId, request);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{solicitudId}/historial")
    public ResponseEntity<java.util.List<SolicitudEstadoHistorialResponse>> historial(@PathVariable Long solicitudId) {
        return ResponseEntity.ok(solicitudService.historial(solicitudId));
    }

    @PostMapping("/{solicitudId}/archivos")
    public ResponseEntity<SolicitudArchivoResponse> agregarArchivo(
            @PathVariable Long solicitudId,
            @Valid @RequestBody CrearSolicitudArchivoRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(solicitudService.agregarArchivo(solicitudId, request));
    }

    @PostMapping(value = "/{solicitudId}/archivos/archivo", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<SolicitudArchivoResponse> agregarArchivoReal(
            @PathVariable Long solicitudId,
            @RequestParam MultipartFile archivo,
            @RequestParam(required = false) String descripcion
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(solicitudService.agregarArchivoReal(solicitudId, archivo, descripcion));
    }

    @GetMapping("/archivos/archivo/{fileName:.+}")
    public ResponseEntity<Resource> descargarArchivo(@PathVariable String fileName) {
        SolicitudService.ArchivoSolicitud archivo = solicitudService.descargarArchivo(fileName);
        return ResponseEntity.ok().contentType(MediaType.parseMediaType(archivo.contentType()))
                .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"" + archivo.fileName() + "\"")
                .body(archivo.resource());
    }

    @PostMapping("/{solicitudId}/cancelar")
    public ResponseEntity<SolicitudResponse> cancelar(
            @PathVariable Long solicitudId,
            @Valid @RequestBody CancelarSolicitudRequest request
    ) {
        return ResponseEntity.ok(solicitudService.cancelar(solicitudId, request));
    }
}
