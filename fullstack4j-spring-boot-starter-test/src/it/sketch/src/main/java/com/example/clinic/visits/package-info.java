/// # Visits
/// > A vet books visits, and sees who comes next.
///
/// ## Operations
/// - `book-visit`: book a visit for a patient, for a reason (`Visits.book`)
/// - `list-upcoming`: list the upcoming visits (`Visits.upcoming`)
///
/// ## Requirements
/// ### R1: List the upcoming visits
/// - R1.1 — The component shall list the upcoming visits, soonest first.
@ApplicationModule
package com.example.clinic.visits;

import org.springframework.modulith.ApplicationModule;
