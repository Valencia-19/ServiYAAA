package com.upeu.technician.controller;

import com.upeu.technician.dto.request.CrearEspecialidadRequest;
import com.upeu.technician.dto.response.EspecialidadResponse;
import com.upeu.technician.service.EspecialidadService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping({"/api/v1/tecnicos/{tecnicoId}/especialidades", "/tecnicos/{tecnicoId}/especialidades"})
@RequiredArgsConstructor
public class EspecialidadController {

    private final EspecialidadService especialidadService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public EspecialidadResponse agregar(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable Long tecnicoId,
            @Valid @RequestBody CrearEspecialidadRequest request
    ) {
        return especialidadService.agregar(tecnicoId, uid(jwt), esAdmin(jwt), request);
    }

    @GetMapping
    public List<EspecialidadResponse> listar(@PathVariable Long tecnicoId) {
        return especialidadService.listar(tecnicoId);
    }

    @DeleteMapping("/{especialidadId}")
    public void eliminar(@AuthenticationPrincipal Jwt jwt, @PathVariable Long tecnicoId, @PathVariable Long especialidadId) {
        especialidadService.eliminar(tecnicoId, especialidadId, uid(jwt), esAdmin(jwt));
    }

    private Long uid(Jwt jwt) {
        Object uid = jwt.getClaim("uid");
        return uid == null ? null : Long.valueOf(uid.toString());
    }

    private boolean esAdmin(Jwt jwt) {
        Object roles = jwt.getClaim("roles");
        return roles instanceof List<?> lista && lista.contains("ADMIN");
    }
}
