package com.example.clinic.visits.entity;

import java.io.Serializable;
import java.time.Instant;

public record Visit(long id, String patient, String reason, Instant at) implements Serializable {
}
