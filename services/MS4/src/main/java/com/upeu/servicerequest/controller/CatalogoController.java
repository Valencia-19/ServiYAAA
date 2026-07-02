package com.upeu.servicerequest.controller;

import com.upeu.servicerequest.dto.request.ActualizarCategoriaServicioRequest;
import com.upeu.servicerequest.dto.request.ActualizarServicioCatalogoRequest;
import com.upeu.servicerequest.dto.request.CrearCategoriaServicioRequest;
import com.upeu.servicerequest.dto.request.CrearServicioCatalogoRequest;
import com.upeu.servicerequest.dto.response.CategoriaServicioResponse;
import com.upeu.servicerequest.dto.response.ServicioCatalogoResponse;
import com.upeu.servicerequest.service.CatalogoService;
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
@RequestMapping("/api/v1/categorias")
@RequiredArgsConstructor
public class CatalogoController {
    private final CatalogoService catalogoService;

    @GetMapping
    public ResponseEntity<List<CategoriaServicioResponse>> listarCategorias() {
        return ResponseEntity.ok(catalogoService.listarCategorias());
    }

    @GetMapping("/admin")
    public ResponseEntity<List<CategoriaServicioResponse>> listarCategoriasAdmin() {
        return ResponseEntity.ok(catalogoService.listarCategoriasAdmin());
    }

    @PostMapping
    public ResponseEntity<CategoriaServicioResponse> crearCategoria(@Valid @RequestBody CrearCategoriaServicioRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(catalogoService.crearCategoria(request));
    }

    @PutMapping("/{categoriaId}")
    public ResponseEntity<CategoriaServicioResponse> actualizarCategoria(
            @PathVariable Long categoriaId,
            @Valid @RequestBody ActualizarCategoriaServicioRequest request
    ) {
        return ResponseEntity.ok(catalogoService.actualizarCategoria(categoriaId, request));
    }

    @DeleteMapping("/{categoriaId}")
    public ResponseEntity<Void> desactivarCategoria(@PathVariable Long categoriaId) {
        catalogoService.desactivarCategoria(categoriaId);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{categoriaId}/servicios")
    public ResponseEntity<List<ServicioCatalogoResponse>> listarServicios(@PathVariable Long categoriaId) {
        return ResponseEntity.ok(catalogoService.listarServicios(categoriaId));
    }

    @GetMapping("/{categoriaId}/servicios/admin")
    public ResponseEntity<List<ServicioCatalogoResponse>> listarServiciosAdmin(@PathVariable Long categoriaId) {
        return ResponseEntity.ok(catalogoService.listarServiciosAdmin(categoriaId));
    }

    @PostMapping("/{categoriaId}/servicios")
    public ResponseEntity<ServicioCatalogoResponse> crearServicio(
            @PathVariable Long categoriaId,
            @Valid @RequestBody CrearServicioCatalogoRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(catalogoService.crearServicio(categoriaId, request));
    }

    @PutMapping("/{categoriaId}/servicios/{servicioId}")
    public ResponseEntity<ServicioCatalogoResponse> actualizarServicio(
            @PathVariable Long categoriaId,
            @PathVariable Long servicioId,
            @Valid @RequestBody ActualizarServicioCatalogoRequest request
    ) {
        return ResponseEntity.ok(catalogoService.actualizarServicio(categoriaId, servicioId, request));
    }

    @DeleteMapping("/{categoriaId}/servicios/{servicioId}")
    public ResponseEntity<Void> desactivarServicio(
            @PathVariable Long categoriaId,
            @PathVariable Long servicioId
    ) {
        catalogoService.desactivarServicio(categoriaId, servicioId);
        return ResponseEntity.noContent().build();
    }
}