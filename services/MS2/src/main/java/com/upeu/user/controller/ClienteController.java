package com.upeu.user.controller;

import com.upeu.user.dto.request.ClienteRequest;
import com.upeu.user.dto.request.ClienteDireccionRequest;
import com.upeu.user.dto.request.ClientePreferenciaRequest;
import com.upeu.user.dto.response.ClienteDireccionResponse;
import com.upeu.user.dto.response.ClientePreferenciaResponse;
import com.upeu.user.dto.response.ClienteResponse;
import com.upeu.user.service.ClienteService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class ClienteController {
    private final ClienteService clienteService;

    @GetMapping("/clientes/internal/auth-user-ids")
    public List<Long> listarAuthUserIdsParaNotificaciones() {
        return clienteService.listarAuthUserIds();
    }

    @GetMapping("/clientes/me/favoritos")
    public ResponseEntity<?> listarFavoritos() {
        return ResponseEntity.ok(clienteService.listarTecnicosFavoritos());
    }

    @PostMapping("/clientes/me/favoritos/{tecnicoId}")
    public ResponseEntity<?> agregarFavorito(@PathVariable Long tecnicoId) {
        return ResponseEntity.status(HttpStatus.CREATED).body(clienteService.agregarTecnicoFavorito(tecnicoId));
    }

    @DeleteMapping("/clientes/me/favoritos/{tecnicoId}")
    public ResponseEntity<Void> quitarFavorito(@PathVariable Long tecnicoId) {
        clienteService.quitarTecnicoFavorito(tecnicoId);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/clientes")
    public ResponseEntity<ClienteResponse> crear(@Valid @RequestBody ClienteRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(clienteService.crear(request));
    }

    @GetMapping("/clientes")
    public List<ClienteResponse> listar() {
        return clienteService.listar();
    }

    @GetMapping("/clientes/{id}")
    public ClienteResponse obtener(@PathVariable Long id) {
        return clienteService.obtener(id);
    }

    @GetMapping("/clientes/me")
    public ClienteResponse obtenerMiPerfil() {
        return clienteService.obtenerMiPerfil();
    }

    @GetMapping("/clientes/auth/{authUserId}")
    public ClienteResponse obtenerPorAuthUserId(@PathVariable Long authUserId) {
        return clienteService.obtenerPorAuthUserId(authUserId);
    }

    @PutMapping("/clientes/{id}")
    public ClienteResponse actualizar(@PathVariable Long id, @Valid @RequestBody ClienteRequest request) {
        return clienteService.actualizar(id, request);
    }

    @DeleteMapping("/clientes/{id}")
    public ResponseEntity<Void> eliminar(@PathVariable Long id) {
        clienteService.eliminar(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/usuarios/{id}/perfil")
    public ClienteResponse perfil(@PathVariable Long id) {
        return clienteService.obtener(id);
    }

    @GetMapping("/usuarios/me/perfil")
    public ClienteResponse miPerfil() {
        return clienteService.obtenerMiPerfil();
    }

    @PutMapping("/usuarios/{id}/perfil")
    public ClienteResponse actualizarPerfil(@PathVariable Long id, @Valid @RequestBody ClienteRequest request) {
        return clienteService.actualizar(id, request);
    }

    @PutMapping("/usuarios/me/perfil")
    public ClienteResponse actualizarMiPerfil(@Valid @RequestBody ClienteRequest request) {
        return clienteService.actualizarMiPerfil(request);
    }

    @GetMapping("/clientes/{id}/direcciones")
    public List<ClienteDireccionResponse> listarDirecciones(@PathVariable Long id) {
        return clienteService.listarDirecciones(id);
    }

    @PostMapping("/clientes/{id}/direcciones")
    public ResponseEntity<ClienteDireccionResponse> agregarDireccion(
            @PathVariable Long id,
            @Valid @RequestBody ClienteDireccionRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(clienteService.agregarDireccion(id, request));
    }

    @PutMapping("/clientes/{id}/direcciones/{direccionId}")
    public ClienteDireccionResponse actualizarDireccion(
            @PathVariable Long id,
            @PathVariable Long direccionId,
            @Valid @RequestBody ClienteDireccionRequest request
    ) {
        return clienteService.actualizarDireccion(id, direccionId, request);
    }

    @DeleteMapping("/clientes/{id}/direcciones/{direccionId}")
    public ResponseEntity<Void> eliminarDireccion(@PathVariable Long id, @PathVariable Long direccionId) {
        clienteService.eliminarDireccion(id, direccionId);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/clientes/{id}/preferencias")
    public ClientePreferenciaResponse obtenerPreferencias(@PathVariable Long id) {
        return clienteService.obtenerPreferencias(id);
    }

    @PutMapping("/clientes/{id}/preferencias")
    public ClientePreferenciaResponse actualizarPreferencias(
            @PathVariable Long id,
            @Valid @RequestBody ClientePreferenciaRequest request
    ) {
        return clienteService.actualizarPreferencias(id, request);
    }
}
