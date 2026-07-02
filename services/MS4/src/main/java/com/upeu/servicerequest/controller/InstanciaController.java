package com.upeu.servicerequest.controller;

import org.slf4j.MDC;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.net.InetAddress;
import java.net.UnknownHostException;
import java.util.LinkedHashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/v1")
public class InstanciaController {

    @Value("${spring.application.name:ms-service-request}")
    private String applicationName;

    @Value("${server.port}")
    private String serverPort;

    @GetMapping("/instancia")
    public Map<String, String> instancia() throws UnknownHostException {
        Map<String, String> response = new LinkedHashMap<>();
        response.put("service", applicationName);
        response.put("port", serverPort);
        response.put("host", InetAddress.getLocalHost().getHostName());
        response.put("correlationId", MDC.get("correlationId"));
        return response;
    }
}
