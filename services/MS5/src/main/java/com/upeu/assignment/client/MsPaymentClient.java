package com.upeu.assignment.client;

import com.upeu.assignment.config.AssignmentFeignConfig;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import java.util.Map;

@FeignClient(name = "ms-payment", configuration = AssignmentFeignConfig.class)
public interface MsPaymentClient {
    @GetMapping("/api/v1/cuentas-desembolso/internal/tecnicos/{tecnicoId}/activa")
    Map<String, Boolean> cuentaActiva(@PathVariable Long tecnicoId);

    @GetMapping("/api/v1/cotizaciones/internal/solicitud/{solicitudId}/aceptada")
    Map<String, Object> cotizacionAceptada(@PathVariable Long solicitudId);
}
