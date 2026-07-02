package com.upeu.payment.service;

import com.upeu.payment.client.MsAssignmentClient;
import com.upeu.payment.dto.external.TecnicoIdentityResponse;
import com.upeu.payment.dto.request.CuentaDesembolsoRequest;
import com.upeu.payment.dto.response.CuentaDesembolsoResponse;
import com.upeu.payment.entity.CuentaDesembolso;
import com.upeu.payment.repository.CuentaDesembolsoRepository;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class CuentaDesembolsoService {
    private final CuentaDesembolsoRepository repository;
    private final MsAssignmentClient msAssignmentClient;

    @Transactional(readOnly = true)
    public CuentaDesembolsoResponse obtenerPropia(Long authUserId) {
        return repository.findByTecnicoAuthUserId(authUserId).map(this::toResponse)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Aun no registraste una cuenta para recibir desembolsos"));
    }

    @Transactional(readOnly = true)
    public boolean tieneCuentaActiva(Long tecnicoId) {
        return repository.findByTecnicoId(tecnicoId)
                .map(cuenta -> "ACTIVA".equals(cuenta.getEstado()))
                .orElse(false);
    }

    @Transactional
    public CuentaDesembolsoResponse guardar(Long authUserId, @Valid CuentaDesembolsoRequest request) {
        TecnicoIdentityResponse tecnico;
        try {
            tecnico = msAssignmentClient.obtenerTecnico(request.getTecnicoId());
        } catch (Exception ex) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "No se pudo validar el perfil tecnico");
        }
        if (tecnico.getAuthUserId() == null || !tecnico.getAuthUserId().equals(authUserId)
                || !Boolean.TRUE.equals(tecnico.getActivo())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "El perfil tecnico no pertenece al usuario autenticado");
        }
        String metodo = request.getMetodo().trim().toUpperCase();
        if (!Set.of("YAPE", "CUENTA_BANCARIA").contains(metodo)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Selecciona Yape o cuenta bancaria");
        }
        if ("YAPE".equals(metodo) && blank(request.getTelefonoYape())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El numero de Yape es obligatorio");
        }
        if ("CUENTA_BANCARIA".equals(metodo)
                && (blank(request.getBanco()) || blank(request.getNumeroCuenta()) || blank(request.getCci()))) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Banco, numero de cuenta y CCI son obligatorios");
        }
        CuentaDesembolso cuenta = repository.findByTecnicoId(request.getTecnicoId())
                .orElseGet(() -> CuentaDesembolso.builder().createdAt(Instant.now()).build());
        cuenta.setTecnicoId(request.getTecnicoId());
        cuenta.setTecnicoAuthUserId(authUserId);
        cuenta.setMetodo(metodo);
        cuenta.setTitular(request.getTitular().trim());
        cuenta.setTipoDocumento(request.getTipoDocumento().trim().toUpperCase());
        cuenta.setNumeroDocumento(request.getNumeroDocumento().trim());
        cuenta.setTelefonoYape(value(request.getTelefonoYape()));
        cuenta.setBanco(value(request.getBanco()));
        cuenta.setNumeroCuenta(value(request.getNumeroCuenta()));
        cuenta.setCci(value(request.getCci()));
        cuenta.setEstado("ACTIVA");
        cuenta.setUpdatedAt(Instant.now());
        return toResponse(repository.save(cuenta));
    }

    private CuentaDesembolsoResponse toResponse(CuentaDesembolso c) {
        return CuentaDesembolsoResponse.builder().id(c.getId()).tecnicoId(c.getTecnicoId())
                .metodo(c.getMetodo()).titular(c.getTitular()).tipoDocumento(c.getTipoDocumento())
                .numeroDocumento(c.getNumeroDocumento()).telefonoYape(c.getTelefonoYape()).banco(c.getBanco())
                .numeroCuenta(c.getNumeroCuenta()).cci(c.getCci()).estado(c.getEstado()).updatedAt(c.getUpdatedAt()).build();
    }

    private boolean blank(String value) { return value == null || value.isBlank(); }
    private String value(String value) { return blank(value) ? null : value.trim(); }
}
