package com.example.clinic.visits;

import java.time.Instant;

import com.example.clinic.visits.boundary.Visits;
import com.example.clinic.visits.entity.Visit;
import dev.jbaby.fullstack4j.springboot.test.sample.SampleClock;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class VisitsTests {

	@Test
	@DisplayName("R1.1 — lists the upcoming visits, soonest first")
	void givenALaterVisitBookedFirst_whenTheUpcomingAreListed_thenTheSoonestComesFirst() {
		// given
		var clock = new SampleClock().startAt(Instant.parse("2026-12-01T10:00:00Z"));
		var visits = new Visits(clock);
		visits.book("Rex", "Vaccination");
		clock.startAt(Instant.parse("2026-12-01T08:00:00Z"));
		visits.book("Mia", "Dental cleaning");

		// when
		var upcoming = visits.upcoming();

		// then
		assertThat(upcoming).extracting(Visit::patient).containsExactly("Mia", "Rex");
	}
}
