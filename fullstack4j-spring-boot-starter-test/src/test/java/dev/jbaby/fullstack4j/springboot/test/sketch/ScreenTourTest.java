/*
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package dev.jbaby.fullstack4j.springboot.test.sketch;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Checks what {@link ScreenTour} writes for the system document, without a browser: the file
 * names, and the list of visits it reads back.
 *
 * @author Daniel Bartl
 */
class ScreenTourTest {

	@Test
	void givenAPersonaAPathAndACaption_whenTheyAreNamed_thenTheFileNameHasNoLeadingHyphen() {
		// given
		String persona = "Staff member";

		// when
		String file = ScreenTour.name(persona) + ScreenTour.slug("/tickets/new") + ScreenTour.slug("A form, with errors");

		// then
		assertThat(file).isEqualTo("staff-member-tickets-new-a-form-with-errors");
		assertThat(ScreenTour.name("full")).isEqualTo("full");
		assertThat(ScreenTour.slug("/")).isEqualTo("-home");
	}

	@Test
	void givenAVisitWithAndWithoutAScreenshot_whenTheyAreWrittenAndRead_thenTheyAreTheSame() {
		// given
		ScreenTour.Screen shot = new ScreenTour.Screen("full", "Vet", "/visits", "com.example.VisitsPage", "Visits",
				"200", "full/vet-visits.png", "Visits · Clinic");
		ScreenTour.Screen refused = new ScreenTour.Screen("empty", "Visitor", "/admin", "com.example.AdminPage", null,
				"403", null, null);

		// when
		ScreenTour.Screen readShot = ScreenTour.Screen.parse(shot.line());
		ScreenTour.Screen readRefused = ScreenTour.Screen.parse(refused.line());

		// then
		assertThat(readShot).isEqualTo(shot);
		assertThat(readRefused).isEqualTo(refused);
	}

}
