package com.upeu.payment.client;

import com.upeu.payment.dto.external.SolicitudResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;

import java.util.Map;

@FeignClient(name = "ms-service-request", path = "/api/v1", fallbackFactory = MsServiceRequestFallbackFactory.class)
public interface MsServiceRequestClient {
    @GetMapping("/solicitudes/{id}")
    SolicitudResponse obtenerSolicitud(@PathVariable("id") Long id);

    @PutMapping("/solicitudes/{id}/estado")
    void actualizarEstado(@PathVariable("id") Long id, @RequestBody Map<String, Object> request);
}
