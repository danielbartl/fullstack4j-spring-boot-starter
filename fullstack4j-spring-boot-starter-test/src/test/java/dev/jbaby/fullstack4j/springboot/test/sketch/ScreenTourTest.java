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

import java.util.List;

import org.apache.wicket.Page;
import org.apache.wicket.markup.html.WebPage;
import org.apache.wicket.protocol.http.WebApplication;
import org.apache.wicket.util.tester.WicketTester;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;

/**
 * Checks what {@link ScreenTour} writes for the system document, without a browser: the file
 * names, the list of visits it reads back, which page a path shows, and what fails the tour.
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

	@Test
	void givenAStopWithAQuery_whenItsPageOpens_thenItIsNoRedirect() {
		// given
		String stop = "/orders?status=OPEN&assignee=none";

		// when
		String redirect = ScreenTour.redirect(stop, "http://localhost:8080/orders?3&status=OPEN&assignee=none");

		// then
		assertThat(redirect).isNull();
	}

	@Test
	void givenAPageThatSendsTheVisitorToSignIn_whenItOpens_thenItIsARedirect() {
		// given
		String stop = "/orders?status=OPEN";

		// when
		String redirect = ScreenTour.redirect(stop, "http://localhost:8080/login;jsessionid=A1B2?0");

		// then
		assertThat(redirect).isEqualTo("/login");
	}

	@Test
	void givenAPageMountedWithAnId_whenAStopNamesOne_thenItBelongsToThatPage() {
		// given
		WicketTester tester = new WicketTester(new Shop());
		ScreenTour tour = ScreenTour.of(tester.getApplication(), "http://localhost:8080");

		// when
		List<String> pages = List.of(tour.pageOf("/orders/1"), tour.pageOf("/orders?status=OPEN"),
				tour.pageOf("/orders/new"), tour.pageOf("/"));
		String unknown = tour.pageOf("/nowhere/at/all");
		tester.destroy();

		// then
		assertThat(pages).containsExactly(OrderPage.class.getName(), OrdersPage.class.getName(),
				NewOrderPage.class.getName(), HomePage.class.getName());
		assertThat(unknown).isNull();
	}

	@Test
	void givenAPageThatAnswersWithAServerError_whenTheTourEnds_thenItFailsAndNamesIt() {
		// given
		List<ScreenTour.Screen> screens = List.of(visit("/orders", null, "500", null));

		// when
		Throwable outcome = catchThrowable(() -> ScreenTour.requireScreens(screens));

		// then
		assertThat(outcome).isInstanceOf(AssertionError.class).hasMessageContaining("Vet on /orders: 500");
	}

	@Test
	void givenAStopWithoutAScreenshot_whenTheTourEnds_thenItFailsAndNamesIt() {
		// given
		List<ScreenTour.Screen> screens = List.of(visit("/orders/9", "An order", "404", null),
				visit("/orders/1", "A shipped order", "redirected to /login", null));

		// when
		Throwable outcome = catchThrowable(() -> ScreenTour.requireScreens(screens));

		// then
		assertThat(outcome).isInstanceOf(AssertionError.class)
			.hasMessageContaining("Vet on /orders/9 (An order): 404")
			.hasMessageContaining("Vet on /orders/1 (A shipped order): redirected to /login");
	}

	@Test
	void givenPagesThatRefuseAPersona_whenTheTourEnds_thenItPasses() {
		// given: who may open what is what the tour records
		List<ScreenTour.Screen> screens = List.of(visit("/admin", null, "403", null),
				visit("/account", null, "redirected to /login", null), visit("/orders", "Orders", "200", "full/vet.png"));

		// when
		Throwable outcome = catchThrowable(() -> ScreenTour.requireScreens(screens));

		// then
		assertThat(outcome).isNull();
	}

	@Test
	void givenAnErrorPageWithAnAddress_whenTheMountedPagesAreFound_thenItIsNotAmongThem() {
		// given: it answers 500 on purpose
		WicketTester tester = new WicketTester(new Shop());

		// when
		var pages = ScreenTour.of(tester.getApplication(), "http://localhost:8080").pages(List.of(OrdersPage.class,
				OrderPage.class, BrokenPage.class));
		tester.destroy();

		// then
		assertThat(pages).containsOnlyKeys("/orders");
	}

	private static ScreenTour.Screen visit(String path, String caption, String outcome, String file) {
		return new ScreenTour.Screen("full", "Vet", path, null, caption, outcome, file, null);
	}

	static class Shop extends WebApplication {

		@Override
		public Class<? extends Page> getHomePage() {
			return HomePage.class;
		}

		@Override
		protected void init() {
			super.init();
			mountPage("/orders", OrdersPage.class);
			mountPage("/orders/new", NewOrderPage.class);
			mountPage("/orders/${id}", OrderPage.class);
			mountPage("/broken", BrokenPage.class);
		}

	}

	public static class HomePage extends WebPage {

	}

	public static class OrdersPage extends WebPage {

	}

	public static class NewOrderPage extends WebPage {

	}

	public static class OrderPage extends WebPage {

	}

	public static class BrokenPage extends WebPage {

		@Override
		public boolean isErrorPage() {
			return true;
		}

	}

}
