package com.upeu.review.client;

import com.upeu.review.config.InternalServiceFeignConfig;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import java.util.Map;

@FeignClient(name = "ms-service-request", configuration = InternalServiceFeignConfig.class)
public interface MsServiceRequestClient {
    @GetMapping("/api/v1/solicitudes/{id}")
    Map<String, Object> obtener(@PathVariable Long id);
}
