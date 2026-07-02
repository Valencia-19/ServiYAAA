package com.upeu.payment.client;

import com.upeu.payment.config.InternalServiceFeignConfig;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import java.util.Map;
import java.util.List;

@FeignClient(name = "ms-auth", path = "/api/v1/auth/internal", configuration = InternalServiceFeignConfig.class)
public interface MsAuthClient {
    @GetMapping("/trabajadores/designado")
    Map<String, Object> obtenerTrabajadorDesignado();

    @GetMapping("/trabajadores/activos")
    List<Map<String, Object>> listarTrabajadoresActivos();
}
