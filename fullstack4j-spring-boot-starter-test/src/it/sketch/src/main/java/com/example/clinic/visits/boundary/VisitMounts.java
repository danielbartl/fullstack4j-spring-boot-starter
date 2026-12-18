package com.example.clinic.visits.boundary;

import dev.jbaby.fullstack4j.springboot.WicketMounts;
import org.apache.wicket.protocol.http.WebApplication;
import org.springframework.stereotype.Component;

@Component
class VisitMounts implements WicketMounts {

	@Override
	public void mount(WebApplication application) {
		application.mountPage("/visits", VisitsPage.class);
	}
}
