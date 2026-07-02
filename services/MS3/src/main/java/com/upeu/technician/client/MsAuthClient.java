package com.upeu.technician.client;

import com.upeu.technician.dto.AssignRoleRequest;
import com.upeu.technician.config.InternalServiceFeignConfig;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

import java.util.Map;


@FeignClient(name = "ms-auth", path = "/api/v1/auth/internal", configuration = InternalServiceFeignConfig.class)
public interface MsAuthClient {

    @PostMapping("/usuarios/{authUserId}/roles")
    Map<String, Object> asignarRol(@PathVariable("authUserId") Long authUserId, @RequestBody AssignRoleRequest request);

    @DeleteMapping("/usuarios/{authUserId}/roles/{rol}")
    Map<String, Object> quitarRol(@PathVariable("authUserId") Long authUserId, @PathVariable("rol") String rol);
    @GetMapping("/usuarios/{authUserId}")
    Map<String, Object> obtenerUsuario(@PathVariable("authUserId") Long authUserId);
}
