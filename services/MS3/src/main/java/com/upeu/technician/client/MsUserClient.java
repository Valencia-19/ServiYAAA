package com.upeu.technician.client;

import com.upeu.technician.config.InternalServiceFeignConfig;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import java.util.List;

@FeignClient(name = "ms-user", configuration = InternalServiceFeignConfig.class)
public interface MsUserClient {
    @GetMapping("/api/v1/clientes/internal/auth-user-ids")
    List<Long> listarAuthUserIds();
}
