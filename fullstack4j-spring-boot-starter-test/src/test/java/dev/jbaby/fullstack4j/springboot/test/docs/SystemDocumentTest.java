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
package dev.jbaby.fullstack4j.springboot.test.docs;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Builds the {@link SystemDocument} of the small shop under {@code src/test/resources/system-document}:
 * {@code ordering} has a brief and a spec with two requirements, {@code billing} only a line in the
 * system brief, and {@code shell} is no capability.
 *
 * @author Daniel Bartl
 */
class SystemDocumentTest {

	@TempDir
	Path project;

	@BeforeEach
	void copyTheShop() throws IOException {
		Path shop = Path.of("src/test/resources/system-document");
		try (Stream<Path> files = Files.walk(shop)) {
			for (Path file : files.filter(Files::isRegularFile).toList()) {
				Path target = this.project.resolve(shop.relativize(file).toString());
				Files.createDirectories(target.getParent());
				Files.copy(file, target);
			}
		}
	}

	@Test
	void givenOneRequirementProvedAndOneFailing_whenTheDocumentIsWritten_thenTheCapabilityIsSpecifiedWithOneProved()
			throws IOException {
		// given
		List<Outcome> outcomes = List.of(passed("R1.1 — keeps a placed order open"),
				failed("R1.2 — rejects an empty order"));

		// when
		Path index = SystemDocument.of(this.project).outcomes(outcomes).write();

		// then
		String overview = Files.readString(index);
		assertThat(overview).contains("<h1>Shop</h1>", "<p class=\"lead\">Let customers order widgets and get them shipped.</p>",
				"<strong>Vision:</strong> Every order arrives.",
				"<a href=\"ordering.html\">Ordering</a>", "chip specified", "1 of 2 proved",
				"<a href=\"billing.html\">Billing</a>", "chip planned", "Version 1.2.3");
		String ordering = Files.readString(this.project.resolve(SystemDocument.DIRECTORY).resolve("ordering.html"));
		assertThat(ordering).contains("Customers order widgets, and the shop ships them.",
				"<span class=\"chip proved\">proved</span> <span class=\"id\">R1.1</span>",
				"<span class=\"chip failing\">failing</span> <span class=\"id\">R1.2</span>",
				"<em>(why: an empty order ships nothing)</em>", "<code>Orders</code>", "Ordering — use case");
	}

	@Test
	void givenACapabilityWithoutCode_whenTheDocumentIsWritten_thenTheGapsListItAndTheOpenIssues() throws IOException {
		// given no tests

		// when
		SystemDocument.of(this.project).write();

		// then
		String gaps = Files.readString(this.project.resolve(SystemDocument.DIRECTORY).resolve("gaps.html"));
		assertThat(gaps).contains("<a href=\"billing.html\">Billing</a>", "R1.1", "R1.2",
				"may a customer cancel a shipped order?", "how many widgets per order?");
		String architecture = Files
			.readString(this.project.resolve(SystemDocument.DIRECTORY).resolve("architecture.html"));
		assertThat(architecture).contains("an order ships once", "one invoice per order", "fullstack4j · Shadwick · JPA");
	}

	@Test
	void givenAComponentThatIsNoCapability_whenTheDocumentIsWritten_thenItIsListedAroundTheCapabilities()
			throws IOException {
		// given shell, which the system brief doesn't name

		// when
		Path index = SystemDocument.of(this.project).write();

		// then
		assertThat(Files.readString(index)).contains("Around the capabilities",
				"<a href=\"shell.html\">Shell</a></th><td>The layout every page shares.");
	}

	@Test
	void givenCodeWithAClassicJavadocAndNoRequirements_whenTheDocumentIsWritten_thenItHasNoSpecAndItsPurpose()
			throws IOException {
		// given stock, whose package-info has a /** */ comment and no requirements

		// when
		Path index = SystemDocument.of(this.project).write();

		// then
		assertThat(Files.readString(index)).contains(
				"<a href=\"stock.html\">Stock</a></th><td>The widgets on the shelves, counted by <code>ordering</code>.",
				"<span class=\"chip no_spec\">no spec</span>");
		assertThat(Files.readString(this.project.resolve(SystemDocument.DIRECTORY).resolve("gaps.html")))
			.contains("Code without a spec", "<a href=\"stock.html\">Stock</a>");
	}

	@Test
	void givenAComponentWithOnlyItsPlaceInTheAppMap_whenTheDocumentIsWritten_thenItIsStillPlanned() throws IOException {
		// given billing's page saying what it will show
		Path billing = this.project.resolve("src/main/java/com/acme/shop/billing/package-info.java");
		Files.createDirectories(billing.getParent());
		Files.writeString(billing, """
				/// # Billing
				/// > Planned: every shipped order gets an invoice
				package com.acme.shop.billing;
				""");

		// when
		SystemDocument.of(this.project).write();

		// then
		Path document = this.project.resolve(SystemDocument.DIRECTORY);
		assertThat(Files.readString(document.resolve("billing.html"))).contains("chip planned",
				"<code>/fullstack4j sketch billing</code>")
			.doesNotContain("Planned: every shipped");
		assertThat(Files.readString(document.resolve("gaps.html")).split("<h2>")).filteredOn(
				(section) -> section.startsWith("Planned capabilities"))
			.singleElement()
			.asString()
			.contains("<a href=\"billing.html\">Billing</a>");
	}

	@Test
	void givenTheSharedLayoutWithoutRequirements_whenTheDocumentIsWritten_thenItIsTheLayoutAndNoGap() throws IOException {
		// given shell, whose boundary is exposed as the layout
		exposeShellAsTheLayout();

		// when
		Path index = SystemDocument.of(this.project).write();

		// then
		Path document = this.project.resolve(SystemDocument.DIRECTORY);
		assertThat(Files.readString(index)).contains("The layout every page shares.</td><td>"
				+ "<span class=\"chip layout\">layout</span>");
		assertThat(Files.readString(document.resolve("shell.html"))).contains("chip layout", "needs no requirements")
			.doesNotContain("/fullstack4j new shell");
		assertThat(codeWithoutASpec()).contains("stock.html").doesNotContain("shell.html");
	}

	@Test
	void givenALayoutThatAlsoHoldsLogic_whenTheDocumentIsWritten_thenItIsCodeWithoutASpec() throws IOException {
		// given shell, with a class in control as well
		exposeShellAsTheLayout();
		Path control = this.project.resolve("src/main/java/com/acme/shop/shell/control/Discounts.java");
		Files.createDirectories(control.getParent());
		Files.writeString(control, "package com.acme.shop.shell.control;\n\npublic class Discounts {\n}\n");

		// when
		SystemDocument.of(this.project).write();

		// then
		assertThat(codeWithoutASpec()).contains("shell.html");
	}

	@Test
	void givenThePackagesOfMovedCodeLeftEmpty_whenTheDocumentIsWritten_thenTheyAreNoComponent() throws IOException {
		// given the directories that git mv leaves behind
		Files.createDirectories(this.project.resolve("src/main/java/com/acme/shop/web/admin"));

		// when
		Path index = SystemDocument.of(this.project).write();

		// then
		assertThat(Files.readString(index)).doesNotContain("web.html");
		assertThat(codeWithoutASpec()).contains("stock.html").doesNotContain("web.html");
	}

	@Test
	void givenACapabilityWithAnEmptyPackage_whenTheDocumentIsWritten_thenItIsStillPlanned() throws IOException {
		// given billing, which the system brief names, without a class
		Files.createDirectories(this.project.resolve("src/main/java/com/acme/shop/billing/boundary"));

		// when
		SystemDocument.of(this.project).write();

		// then
		assertThat(Files.readString(this.project.resolve(SystemDocument.DIRECTORY).resolve("billing.html")))
			.contains("chip planned");
		assertThat(codeWithoutASpec()).doesNotContain("billing.html");
	}

	@Test
	void givenABriefWithItsActorAndOperations_whenTheDocumentIsWritten_thenTheOverviewShowsWhoDoesWhat()
			throws IOException {
		// given a brief whose second operation isn't in the spec yet
		brief("ordering", """
				## Actors
				- primary: a customer
				- supporting: `billing` — capability; the invoice
				- supporting: the parcel service — external; picks the order up

				## Main scenario
				1. `place-order` — the customer orders a widget.
				2. The system hands it over, then `track-order` — the customer asks where it is.
				""");

		// when
		Path index = SystemDocument.of(this.project).write();

		// then
		assertThat(Files.readString(index)).contains(">Who does what</h2>", "<title>Customer uses Ordering</title>",
				"<title>Ordering relies on Parcel service</title>", ">Place order</tspan>",
				"<td>Customer</td><td>Place order, Track order (planned)</td><td>Parcel service</td>");
	}

	@Test
	void givenABriefThatNamesSeveralActorsAtOnce_whenTheDocumentIsWritten_thenEachIsTheSystemBriefsActor()
			throws IOException {
		// given
		systemActors("a customer — orders widgets", "a user — looks around", "a power user — orders many");
		brief("ordering", """
				## Actors
				- primary: a signed-in customer or power user
				- primary: another program that reads the orders; which one is not known
				""");

		// when
		Path index = SystemDocument.of(this.project).write();

		// then
		assertThat(Files.readString(index))
			.contains("<td>Customer, Power user, Another program that reads the orders</td>")
			.doesNotContain("User uses Ordering", "Signed-in");
	}

	@Test
	void givenStepsThatSayWhoDoesThem_whenTheDocumentIsWritten_thenEachUseCaseNamesThoseWhoDoIt() throws IOException {
		// given one step for everybody, and a program the step names by its short name
		systemActors("a customer — orders widgets", "a clerk — runs the shop");
		brief("ordering", """
				## Actors
				- primary: a customer
				- primary: a clerk
				- primary: another program that reads the orders

				## Main scenario
				1. `place-order` — the customer orders a widget from the clerk.
				2. `list-my-orders` — the customer asks for theirs; `list-all-orders` — a signed-in clerk asks for all.
				3. `cancel-order` — the buyer, the customer or a clerk cancels it,
				   and the system tells the customer.
				4. `export-orders` — another program asks for them.
				5. `propose-order` — when a customer or clerk describes a widget, the system drafts an order.
				6. `show-order` — a customer, a clerk or another program opens one.
				""");

		// when
		Path index = SystemDocument.of(this.project).write();

		// then
		assertThat(Files.readString(index)).contains(">Customer</tspan></text>", ">Another program</tspan></text>",
				"<td>Place order (Customer), ",
				"List my orders (planned; Customer), List all orders (planned; Clerk), "
						+ "Cancel order (planned; Buyer, Customer, Clerk), Export orders (planned; Another program), "
						+ "Propose order (planned; Customer, Clerk), Show order (planned)</td>",
				"Under a use case stand those who do it, where the brief names only some of them.");
	}

	@Test
	void givenStepsThatDontSayClearlyWhoDoesThem_whenTheDocumentIsWritten_thenNobodyIsNamed() throws IOException {
		// given
		systemActors("a customer — orders widgets", "a clerk — runs the shop");
		brief("ordering", """
				## Actors
				- primary: a customer
				- primary: a clerk

				## Main scenario
				1. `place-order` — the person orders a widget for a customer.
				2. `cancel-order` — the customer or the buyer cancels it.
				3. `ship-order` — the system, once a clerk is there, ships it.
				""");

		// when
		Path index = SystemDocument.of(this.project).write();

		// then
		assertThat(Files.readString(index))
			.contains("<td>Place order, Cancel order (planned), Ship order (planned)</td>")
			.doesNotContain("Under a use case stand");
	}

	@Test
	void givenACapabilityWithoutABrief_whenTheDocumentIsWritten_thenItsActorComesFromTheSystemBrief()
			throws IOException {
		// given billing, which "a customer gets", and ordering, whose brief names no operation

		// when
		Path index = SystemDocument.of(this.project).write();

		// then
		assertThat(Files.readString(index)).contains("<title>Customer uses Billing</title>",
				"Ordering</a></th><td>Customer</td><td>Place order</td><td>—</td>");
	}

	@Test
	void givenAnExternalSystemInTheInteractions_whenTheDocumentIsWritten_thenTheCapabilityReliesOnIt()
			throws IOException {
		// given
		systemActors("a customer — orders widgets");
		Path brief = this.project.resolve("docs/briefs/system-brief.md");
		Files.writeString(brief, Files.readString(brief)
			.replace("## Capabilities", "- external: a mail server — sends the invoices\n\n## Capabilities")
			.replace("## Interactions\n", "## Interactions\n- `billing` relies on the mail server for the invoices\n"));

		// when
		SystemDocument.of(this.project).write();

		// then
		assertThat(page("billing")).contains(">Who does what</h3>", "<title>Billing relies on Mail server</title>");
		assertThat(page("ordering")).contains(">Who does what</h3>").doesNotContain("Mail server");
	}

	@Test
	void givenAComponentThatNoActorUses_whenTheDocumentIsWritten_thenItsPageHasNoUseCases() throws IOException {
		// given shell, which is no capability

		// when
		SystemDocument.of(this.project).write();

		// then
		assertThat(page("shell")).doesNotContain("Who does what");
	}

	@Test
	void givenNoBriefs_whenTheDocumentIsWritten_thenThereAreNoUseCases() throws IOException {
		// given
		Files.delete(this.project.resolve("docs/briefs/system-brief.md"));
		Files.delete(this.project.resolve("docs/briefs/ordering-brief.md"));

		// when
		Path index = SystemDocument.of(this.project).write();

		// then
		assertThat(Files.readString(index)).contains("ordering.html").doesNotContain("Who does what");
	}

	private void brief(String component, String text) throws IOException {
		Files.writeString(this.project.resolve("docs/briefs/" + component + "-brief.md"),
				"# " + component + " — use case\n\n" + text);
	}

	private void systemActors(String... actors) throws IOException {
		Path brief = this.project.resolve("docs/briefs/system-brief.md");
		Files.writeString(brief, Files.readString(brief)
			.replace("- primary: a customer — orders widgets\n", "- primary: " + String.join("\n- primary: ", actors) + "\n"));
	}

	private String page(String component) throws IOException {
		return Files.readString(this.project.resolve(SystemDocument.DIRECTORY).resolve(component + ".html"));
	}

	private void exposeShellAsTheLayout() throws IOException {
		Path boundary = this.project.resolve("src/main/java/com/acme/shop/shell/boundary/package-info.java");
		Files.createDirectories(boundary.getParent());
		Files.writeString(boundary, """
				/// The page layout every component's pages extend.
				@NamedInterface("layout")
				package com.acme.shop.shell.boundary;

				import org.springframework.modulith.NamedInterface;
				""");
	}

	private String codeWithoutASpec() throws IOException {
		String gaps = Files.readString(this.project.resolve(SystemDocument.DIRECTORY).resolve("gaps.html"));
		return Stream.of(gaps.split("<h2>")).filter((section) -> section.startsWith("Code without a spec"))
			.findFirst()
			.orElseThrow();
	}

	private static Outcome passed(String name) {
		return new Outcome("com.acme.shop.ordering.OrdersTests", name, name, Outcome.Status.PASSED);
	}

	private static Outcome failed(String name) {
		return new Outcome("com.acme.shop.ordering.OrdersTests", name, name, Outcome.Status.FAILED);
	}

}
