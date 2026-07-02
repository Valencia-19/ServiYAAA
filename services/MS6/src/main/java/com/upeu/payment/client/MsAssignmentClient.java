package com.upeu.payment.client;

import com.upeu.payment.config.InternalServiceFeignConfig;
import com.upeu.payment.dto.external.TecnicoIdentityResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.*;

@FeignClient(name = "ms-assignment", path = "/api/v1/asignaciones", configuration = InternalServiceFeignConfig.class)
public interface MsAssignmentClient {
    @GetMapping("/internal/tecnicos/{tecnicoId}")
    TecnicoIdentityResponse obtenerTecnico(@PathVariable("tecnicoId") Long tecnicoId);
}
