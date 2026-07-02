package com.upeu.gateway;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(properties = {
		"spring.cloud.config.import-check.enabled=false",
		"spring.cloud.config.fail-fast=false",
		"CONFIG_SERVER_IMPORT=optional:configserver:http://localhost:7071",
		"eureka.client.enabled=false"
})
class GatewayApplicationTests {

	@Test
	void contextLoads() {
	}

}
