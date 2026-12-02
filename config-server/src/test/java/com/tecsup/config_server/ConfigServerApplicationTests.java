package com.tecsup.config_server;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

// En las pruebas no se clona el repositorio (no requiere internet)
@SpringBootTest(properties = "spring.cloud.config.server.git.clone-on-start=false")
class ConfigServerApplicationTests {

	@Test
	void contextLoads() {
	}
}
