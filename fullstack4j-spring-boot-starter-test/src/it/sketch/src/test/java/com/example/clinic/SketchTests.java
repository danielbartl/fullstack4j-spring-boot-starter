package com.example.clinic;

import dev.jbaby.fullstack4j.springboot.test.sketch.SketchToolbar;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.test.web.servlet.assertj.MockMvcTester;

import static org.assertj.core.api.Assertions.assertThat;

// the sketch as people click through it: sample data from the test starter's Faker, and the toolbar
@SpringBootTest
@AutoConfigureMockMvc
@Import({ SampleData.class, SketchToolbar.class })
class SketchTests {

	@Autowired
	MockMvcTester mvc;

	@Test
	void givenTheSampleData_whenTheVisitsOpen_thenTheyShowTheSampleReasonsAndTheToolbar() {
		// given the five sample visits
		var session = new MockHttpSession();

		// when: Wicket renders the page into the session and redirects to it
		var redirect = this.mvc.get().uri("/visits").session(session).exchange();
		var rendered = "/" + redirect.getResponse().getRedirectedUrl().replaceFirst("^\\./", "");
		var page = this.mvc.get().uri(rendered).session(session).exchange();

		// then
		assertThat(page).hasStatusOk().bodyText().containsAnyOf("Vaccination", "Limping on the left paw",
				"Annual check-up", "Dental cleaning")
			.contains("bar.id = 'fullstack4j-sketch-toolbar'")
			// the script adds the bar only while nothing on the page has its id
			.doesNotContain("id=\"fullstack4j-sketch-toolbar\"");
	}

	@Test
	void givenTheVetPersona_whenTheToolbarSignsIn_thenTheSessionHoldsTheVet() {
		// given
		var session = new MockHttpSession();

		// when
		var signIn = this.mvc.get().uri("/sketch/as/0").param("back", "/visits").session(session).exchange();

		// then
		assertThat(signIn).hasStatus(303).hasHeader("Location", "/visits");
		var context = (SecurityContext) session
			.getAttribute(HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY);
		assertThat(context.getAuthentication().getName()).isEqualTo("vet@clinic.example");
	}
}
