package com.example.clinic;

import java.time.Duration;
import java.time.Instant;

import com.example.clinic.visits.boundary.Visits;
import dev.jbaby.fullstack4j.springboot.test.sample.SampleClock;
import dev.jbaby.fullstack4j.springboot.test.sample.SignedInAs;
import dev.jbaby.fullstack4j.springboot.test.sketch.Personas;
import net.datafaker.Faker;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;

// a vet and five visits, booked through the facade as the vet
@TestConfiguration(proxyBeanMethods = false)
public class SampleData {

	@Bean
	@Primary
	SampleClock sampleClock() {
		return new SampleClock();
	}

	@Bean
	Personas personas() {
		return new Personas();
	}

	@Bean
	ApplicationRunner bookSampleVisits(Faker faker, Personas personas, SampleClock clock,
			InMemoryUserDetailsManager accounts, Visits visits) {
		return (args) -> {
			accounts.createUser(User.withUsername("vet@clinic.example").password("{noop}secret").roles("VET").build());
			personas.add("Vet", "vet@clinic.example");
			clock.startAt(Instant.parse("2026-12-01T09:00:00Z"));
			for (int i = 0; i < 5; i++) {
				new SignedInAs(accounts).run("vet@clinic.example",
						() -> visits.book(faker.name().fullName(), faker.resolve("clinic.reason")));
				clock.advance(Duration.ofHours(3));
			}
			clock.live();
		};
	}
}
