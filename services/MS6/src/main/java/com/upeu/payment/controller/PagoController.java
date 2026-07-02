package com.upeu.payment.controller;

import com.upeu.payment.dto.request.ActualizarEstadoPagoRequest;
import com.upeu.payment.dto.request.ActualizarPagoRequest;
import com.upeu.payment.dto.request.CrearPagoRequest;
import com.upeu.payment.dto.response.PagoResponse;
import com.upeu.payment.dto.response.ComprobantePagoResponse;
import com.upeu.payment.dto.response.IdentidadDniResponse;
import com.upeu.payment.dto.response.ComprobanteDesembolsoResponse;
import com.upeu.payment.dto.request.RegistrarDesembolsoRequest;
import com.upeu.payment.service.IdentidadService;
import com.upeu.payment.service.PagoService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.core.io.Resource;
import org.springframework.http.MediaType;

import java.util.List;
import java.util.Set;

@RestController
@RequestMapping("/api/v1/pagos")
@RequiredArgsConstructor
public class PagoController {
    private final PagoService pagoService;
    private final IdentidadService identidadService;

    @GetMapping("/identidad/dni/{dni}")
    public IdentidadDniResponse consultarDni(@PathVariable String dni) {
        return identidadService.consultarDni(dni);
    }

    @GetMapping
    public List<PagoResponse> listar(
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam(value = "clienteId", required = false) Long clienteId,
            @RequestParam(value = "tecnicoId", required = false) Long tecnicoId,
            @RequestParam(value = "estado", required = false) String estado
    ) {
        return pagoService.listar(clienteId, tecnicoId, estado, uid(jwt), esAdmin(jwt));
    }

    @PostMapping
    public ResponseEntity<PagoResponse> crear(
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody CrearPagoRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(pagoService.crear(request, uid(jwt), esAdmin(jwt)));
    }

    @GetMapping("/{id}")
    public PagoResponse obtener(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id) {
        return pagoService.obtener(id, uid(jwt), esAdmin(jwt));
    }

    @GetMapping("/tecnico/me")
    public List<PagoResponse> pagosTecnico(@AuthenticationPrincipal Jwt jwt) {
        return pagoService.listarPagosTecnico(uid(jwt));
    }

    @GetMapping("/desembolsos")
    public List<PagoResponse> desembolsos(@AuthenticationPrincipal Jwt jwt) {
        return pagoService.listarDesembolsos(uid(jwt), esAdmin(jwt));
    }

    @PostMapping("/{id}/asignar-desembolso")
    public PagoResponse asignarDesembolso(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id) {
        return pagoService.asignarDesembolso(id, uid(jwt), esAdmin(jwt));
    }

    @PostMapping("/{id}/registrar-desembolso")
    public PagoResponse registrarDesembolso(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable Long id,
            @Valid @RequestBody RegistrarDesembolsoRequest request) {
        return pagoService.registrarDesembolso(id, uid(jwt), esAdmin(jwt),
                request.getNumeroOperacion(), request.getObservacion());
    }

    @GetMapping("/{id}/comprobante-desembolso")
    public ComprobanteDesembolsoResponse comprobanteDesembolso(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id) {
        return pagoService.obtenerComprobanteDesembolso(id, uid(jwt), esAdmin(jwt), esTrabajador(jwt));
    }

    @GetMapping("/{id}/comprobante")
    public ComprobantePagoResponse comprobante(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id) {
        return pagoService.obtenerComprobante(id, uid(jwt), esAdmin(jwt));
    }

    @RequestMapping(value = "/{id}", method = RequestMethod.HEAD)
    public ResponseEntity<Void> existe(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id) {
        pagoService.obtener(id, uid(jwt), esAdmin(jwt));
        return ResponseEntity.ok().build();
    }

    @PutMapping("/{id}")
    public PagoResponse actualizar(@PathVariable Long id, @Valid @RequestBody ActualizarPagoRequest request) {
        return pagoService.actualizar(id, request);
    }

    @PatchMapping("/{id}/estado")
    public PagoResponse actualizarEstado(@PathVariable Long id, @Valid @RequestBody ActualizarEstadoPagoRequest request) {
        return pagoService.actualizarEstado(id, request);
    }

    @PostMapping("/{id}/confirmar-servicio")
    public PagoResponse confirmarServicio(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id) {
        return pagoService.confirmarServicio(id, uid(jwt), esAdmin(jwt));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminar(@PathVariable Long id) {
        pagoService.eliminar(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/solicitud/{solicitudId}")
    public List<PagoResponse> porSolicitud(@AuthenticationPrincipal Jwt jwt, @PathVariable Long solicitudId) {
        return pagoService.listarPorSolicitud(solicitudId, uid(jwt), esAdmin(jwt));
    }

    @RequestMapping(method = RequestMethod.OPTIONS)
    public ResponseEntity<Void> opcionesColeccion() {
        return opciones(HttpMethod.GET, HttpMethod.HEAD, HttpMethod.POST, HttpMethod.OPTIONS);
    }

    @RequestMapping(value = "/{id}", method = RequestMethod.OPTIONS)
    public ResponseEntity<Void> opcionesRecurso() {
        return opciones(HttpMethod.GET, HttpMethod.HEAD, HttpMethod.PUT, HttpMethod.PATCH, HttpMethod.DELETE, HttpMethod.OPTIONS);
    }

    private ResponseEntity<Void> opciones(HttpMethod... metodos) {
        HttpHeaders headers = new HttpHeaders();
        headers.setAllow(Set.of(metodos));
        return new ResponseEntity<>(headers, HttpStatus.NO_CONTENT);
    }

    private Long uid(Jwt jwt) {
        if (jwt == null || jwt.getClaim("uid") == null) {
            return null;
        }
        return Long.valueOf(jwt.getClaim("uid").toString());
    }

    private boolean esAdmin(Jwt jwt) {
        Object roles = jwt == null ? null : jwt.getClaim("roles");
        return roles instanceof List<?> lista && lista.contains("ADMIN");
    }

    private boolean esTrabajador(Jwt jwt) {
        Object roles = jwt == null ? null : jwt.getClaim("roles");
        return roles instanceof List<?> lista && lista.contains("TRABAJADOR");
    }
}
