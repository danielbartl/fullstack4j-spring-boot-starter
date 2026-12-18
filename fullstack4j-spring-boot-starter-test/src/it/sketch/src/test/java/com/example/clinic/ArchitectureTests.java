package com.example.clinic;

import dev.jbaby.fullstack4j.springboot.test.Fullstack4jRules;
import org.junit.jupiter.api.Test;
import org.springframework.modulith.core.ApplicationModules;

class ArchitectureTests {

	@Test
	void componentsUseOnlyWhatOthersExpose() {
		ApplicationModules.of(ClinicApplication.class).verify();
	}

	@Test
	void followsTheFullstack4jRules() {
		Fullstack4jRules.builder(ClinicApplication.class)
			.build()
			.checkAll();
	}
}
