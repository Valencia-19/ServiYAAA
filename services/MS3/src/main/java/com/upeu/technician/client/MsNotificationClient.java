package com.upeu.technician.client;

import com.upeu.technician.config.InternalServiceFeignConfig;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import java.util.Map;

@FeignClient(name = "ms-notification", configuration = InternalServiceFeignConfig.class)
public interface MsNotificationClient {
    @PostMapping("/api/v1/notificaciones")
    Map<String, Object> crear(@RequestBody Map<String, Object> request);
}
