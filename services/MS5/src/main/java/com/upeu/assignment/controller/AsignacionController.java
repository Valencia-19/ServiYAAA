package com.upeu.assignment.controller;

import com.upeu.assignment.dto.AsignacionResponse;
import com.upeu.assignment.dto.CandidatoDto;
import com.upeu.assignment.service.AsignacionService;
import lombok.RequiredArgsConstructor;
import org.springframework.core.env.Environment;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;
import java.util.Map;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.RequestBody;
import java.util.Objects;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/asignaciones")
public class AsignacionController {

    private final AsignacionService asignacionService;
    private final Environment environment;

    @GetMapping("/internal/tecnicos/{tecnicoId}")
    public ResponseEntity<com.upeu.assignment.dto.TecnicoResponse> obtenerTecnicoInterno(
            @PathVariable Long tecnicoId) {
        return ResponseEntity.ok(asignacionService.obtenerTecnicoInterno(tecnicoId));
    }

    @PostMapping("/auto/{solicitudId}")
    public ResponseEntity<com.upeu.assignment.dto.AsignacionOfertaResponse> autoAsignar(@PathVariable Long solicitudId) {
        return ResponseEntity.ok(asignacionService.autoAsignar(solicitudId));
    }

    @GetMapping("/candidatos/{solicitudId}")
    public ResponseEntity<List<CandidatoDto>> obtenerCandidatos(@PathVariable Long solicitudId) {
        return ResponseEntity.ok(asignacionService.obtenerCandidatos(solicitudId));
    }

    @GetMapping("/cliente/{solicitudId}/candidatos")
    public ResponseEntity<com.upeu.assignment.dto.CandidatoPageResponse> buscarParaCliente(
            @PathVariable Long solicitudId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "5") int size,
            @RequestParam(required = false) Double distanciaMaxKm,
            @RequestParam(required = false) Double rankingMinimo,
            @RequestParam(required = false) String texto
    ) {
        return ResponseEntity.ok(asignacionService.buscarCandidatosCliente(
                solicitudId, page, size, distanciaMaxKm, rankingMinimo, texto));
    }

    @PostMapping("/cliente/{solicitudId}/tecnico/{tecnicoId}")
    public ResponseEntity<com.upeu.assignment.dto.AsignacionOfertaResponse> seleccionarParaCliente(
            @PathVariable Long solicitudId, @PathVariable Long tecnicoId
    ) {
        return ResponseEntity.ok(asignacionService.seleccionarTecnicoCliente(solicitudId, tecnicoId));
    }

    @GetMapping("/tecnicos/{tecnicoId}/historial-publico")
    public ResponseEntity<List<Map<String, Object>>> historialPublico(@PathVariable Long tecnicoId) {
        return ResponseEntity.ok(asignacionService.historialPublicoTecnico(tecnicoId));
    }

    @PostMapping("/manual/{solicitudId}/tecnico/{tecnicoId}")
    public ResponseEntity<com.upeu.assignment.dto.AsignacionOfertaResponse> asignarManualmente(@PathVariable Long solicitudId, @PathVariable Long tecnicoId) {
        return ResponseEntity.ok(asignacionService.asignarManualmente(solicitudId, tecnicoId));
    }

    @GetMapping("/ofertas/tecnico/{tecnicoId}")
    public ResponseEntity<List<com.upeu.assignment.dto.AsignacionOfertaResponse>> listarOfertasPorTecnico(@PathVariable Long tecnicoId) {
        return ResponseEntity.ok(asignacionService.listarOfertasPorTecnico(tecnicoId));
    }

    @GetMapping("/ofertas/{ofertaId}/detalle")
    public ResponseEntity<com.upeu.assignment.dto.OfertaDetalleResponse> detalleOferta(
            @PathVariable Long ofertaId
    ) {
        return ResponseEntity.ok(asignacionService.obtenerDetalleOferta(ofertaId));
    }

    @GetMapping("/tecnico/{tecnicoId}")
    public ResponseEntity<List<AsignacionResponse>> listarTrabajosPorTecnico(@PathVariable Long tecnicoId) {
        return ResponseEntity.ok(asignacionService.listarTrabajosPorTecnico(tecnicoId));
    }

    @PostMapping("/ofertas/{ofertaId}/aceptar")
    public ResponseEntity<AsignacionResponse> aceptarOferta(@PathVariable Long ofertaId) {
        return ResponseEntity.ok(asignacionService.aceptarOferta(ofertaId));
    }

    @PostMapping("/ofertas/{ofertaId}/rechazar")
    public ResponseEntity<com.upeu.assignment.dto.AsignacionOfertaResponse> rechazarOferta(@PathVariable Long ofertaId) {
        return ResponseEntity.ok(asignacionService.rechazarOferta(ofertaId));
    }

    @GetMapping("/instancia")
    public Map<String, String> instancia() {
        String service = Objects.toString(environment.getProperty("spring.application.name"), "unknown");
        String port = Objects.toString(environment.getProperty("local.server.port"),
                Objects.toString(environment.getProperty("server.port"), "unknown"));
        String instanceId = Objects.toString(environment.getProperty("eureka.instance.instance-id"), "unknown");
        return Map.of("service", service, "port", port, "instanceId", instanceId);
    }

    @PostMapping("/reportes")
    public ResponseEntity<Map<String, Object>> reportar(
            @Valid @RequestBody com.upeu.assignment.dto.CrearTecnicoReporteRequest request
    ) {
        return ResponseEntity.status(org.springframework.http.HttpStatus.CREATED).body(
                asignacionService.reportarTecnico(request.getSolicitudId(), request.getTecnicoId(), request.getMotivo()));
    }

    @GetMapping("/reportes")
    public ResponseEntity<List<Map<String, Object>>> listarReportes() {
        return ResponseEntity.ok(asignacionService.listarReportes());
    }

    @GetMapping("/evaluaciones/candidatos/{solicitudId}")
    public ResponseEntity<List<CandidatoDto>> obtenerCotizadores(@PathVariable Long solicitudId) {
        return ResponseEntity.ok(asignacionService.obtenerCotizadores(solicitudId));
    }

    @PostMapping("/evaluaciones/solicitud/{solicitudId}/tecnico/{tecnicoId}")
    public ResponseEntity<com.upeu.assignment.dto.CotizacionEvaluacionResponse> enviarEvaluacion(
            @PathVariable Long solicitudId, @PathVariable Long tecnicoId,
            @RequestParam(defaultValue = "VIRTUAL") String tipo
    ) {
        return ResponseEntity.ok(asignacionService.enviarEvaluacion(solicitudId, tecnicoId, tipo));
    }

    @GetMapping("/evaluaciones/solicitud/{solicitudId}")
    public ResponseEntity<List<com.upeu.assignment.dto.CotizacionEvaluacionResponse>> listarEvaluacionesSolicitud(
            @PathVariable Long solicitudId
    ) {
        return ResponseEntity.ok(asignacionService.listarEvaluacionesSolicitud(solicitudId));
    }

    @GetMapping("/evaluaciones/tecnico/{tecnicoId}")
    public ResponseEntity<List<com.upeu.assignment.dto.CotizacionEvaluacionResponse>> listarEvaluacionesTecnico(
            @PathVariable Long tecnicoId
    ) {
        return ResponseEntity.ok(asignacionService.listarEvaluacionesTecnico(tecnicoId));
    }

    @PostMapping("/evaluaciones/{id}/aceptar")
    public ResponseEntity<com.upeu.assignment.dto.CotizacionEvaluacionResponse> aceptarEvaluacion(@PathVariable Long id) {
        return ResponseEntity.ok(asignacionService.responderEvaluacion(id, true));
    }

    @PostMapping("/evaluaciones/{id}/rechazar")
    public ResponseEntity<com.upeu.assignment.dto.CotizacionEvaluacionResponse> rechazarEvaluacion(@PathVariable Long id) {
        return ResponseEntity.ok(asignacionService.responderEvaluacion(id, false));
    }
}
