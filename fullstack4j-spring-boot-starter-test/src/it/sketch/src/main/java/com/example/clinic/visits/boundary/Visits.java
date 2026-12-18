package com.example.clinic.visits.boundary;

import java.time.Clock;
import java.time.Duration;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

import com.example.clinic.visits.entity.Visit;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Component;

// sketch: keeps the visits in memory until the component is applied
@Component
public class Visits {

	private final Clock clock;

	private final Map<Long, Visit> visits = new ConcurrentHashMap<>();

	private final AtomicLong ids = new AtomicLong();

	public Visits(Clock clock) {
		this.clock = clock;
	}

	public List<Visit> upcoming() {
		return this.visits.values().stream().sorted(Comparator.comparing(Visit::at)).toList();
	}

	@PreAuthorize("hasRole('VET')")
	public Visit book(String patient, String reason) {
		Visit visit = new Visit(this.ids.incrementAndGet(), patient, reason,
				this.clock.instant().plus(Duration.ofDays(1)));
		this.visits.put(visit.id(), visit);
		return visit;
	}
}
