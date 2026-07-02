package com.upeu.technician.controller;

import com.upeu.technician.dto.request.CrearPromocionRequest;
import com.upeu.technician.dto.request.RevisarPromocionRequest;
import com.upeu.technician.dto.response.PromocionResponse;
import com.upeu.technician.service.PromocionService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/v1/tecnicos/promociones")
@RequiredArgsConstructor
public class PromocionController {
    private final PromocionService promocionService;

    @GetMapping public List<PromocionResponse> publicadas() { return promocionService.listarPublicadas(); }
    @GetMapping("/mias") public List<PromocionResponse> mias(@AuthenticationPrincipal Jwt jwt) { return promocionService.listarMias(uid(jwt)); }
    @PostMapping @ResponseStatus(HttpStatus.CREATED)
    public PromocionResponse crear(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody CrearPromocionRequest request) {
        return promocionService.crear(uid(jwt), request);
    }
    @GetMapping("/admin") public List<PromocionResponse> admin(@RequestParam(required = false) String estado) {
        return promocionService.listarAdmin(estado);
    }
    @PatchMapping("/{id}/aprobar") public PromocionResponse aprobar(@PathVariable Long id, @RequestBody(required = false) RevisarPromocionRequest request) {
        return promocionService.revisar(id, true, request);
    }
    @PatchMapping("/{id}/rechazar") public PromocionResponse rechazar(@PathVariable Long id, @RequestBody(required = false) RevisarPromocionRequest request) {
        return promocionService.revisar(id, false, request);
    }
    private Long uid(Jwt jwt) { Object uid = jwt.getClaim("uid"); return uid == null ? null : Long.valueOf(uid.toString()); }
}
