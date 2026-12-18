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
package dev.jbaby.fullstack4j.springboot.test;

import java.util.List;
import java.util.Set;

import com.tngtech.archunit.ArchConfiguration;
import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.lang.ArchRule;
import dev.jbaby.fullstack4j.springboot.test.rules.conforming.ShopApplication;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Checks each fullstack4j rule against three applications under {@code rules}: one that follows every
 * rule, one that breaks each rule at least once, and one with nothing to check yet. Taikai's own rules
 * are checked end to end by the integration tests, since Taikai leaves test classes like these out.
 *
 * @author Daniel Bartl
 */
class Fullstack4jRulesTest {

	static final String CONFORMING = "dev.jbaby.fullstack4j.springboot.test.rules.conforming";

	static final String VIOLATING = "dev.jbaby.fullstack4j.springboot.test.rules.violating";

	static final String EMPTY = "dev.jbaby.fullstack4j.springboot.test.rules.empty";

	@AfterEach
	void resetArchUnit() {
		ArchConfiguration.get().reset();
	}

	@Test
	void aConformingApplicationBreaksNoRule() {
		JavaClasses classes = classesIn(CONFORMING);

		assertThat(Fullstack4jRules.rules(CONFORMING, Set.of("shell")))
			.allSatisfy((rule) -> assertThat(violations(rule, classes)).as(rule.getDescription()).isEmpty());
	}

	@Test
	void anApplicationWithNothingToCheckYetBreaksNoRule() {
		ArchConfiguration.get().setProperty("archRule.failOnEmptyShould", "true");
		JavaClasses classes = classesIn(EMPTY);

		assertThat(Fullstack4jRules.rules(EMPTY))
			.allSatisfy((rule) -> assertThat(violations(rule, classes)).as(rule.getDescription()).isEmpty());
	}

	@Test
	void componentsAreNamedAfterBusinessCapabilities() {
		assertThat(violations(Fullstack4jRules.componentsAreBusinessCapabilities(VIOLATING)))
			.satisfiesExactlyInAnyOrder(
					(violation) -> assertThat(violation)
						.contains("violating.shared.Money is in component shared, which isn't named after"),
					(violation) -> assertThat(violation).contains(
							"violating.invoiceprocessing.boundary.Batch is in component invoiceprocessing, which isn't"),
					(violation) -> assertThat(violation).contains("violating.ordering.web.OrderForm is in ordering.web, "
							+ "but a business component holds only ordering.boundary, ordering.control and ordering.entity"));
	}

	@Test
	void componentsKeepOnlyTheirSpecAtTheTop() {
		assertThat(violations(Fullstack4jRules.componentsKeepOnlyTheirSpecAtTheTop(VIOLATING)))
			.satisfiesExactlyInAnyOrder(
					(violation) -> assertThat(violation)
						.contains("violating.billing.BillingHelper is in the base package of billing, which holds only"),
					(violation) -> assertThat(violation)
						.contains("violating.shared.Money is in the base package of shared"));
	}

	@Test
	void layersPointDownward() {
		assertThat(violations(Fullstack4jRules.layersPointDownward(VIOLATING)))
			.satisfiesExactly((violation) -> assertThat(violation).contains(
					"violating.ordering.control.Shipping in control uses " + VIOLATING + ".ordering.boundary.OrdersPage in boundary"));
	}

	@Test
	void componentsMeetThroughControlAndEntity() {
		assertThat(violations(Fullstack4jRules.componentsMeetThroughControlAndEntity(VIOLATING, Set.of())))
			.satisfiesExactlyInAnyOrder(
					(violation) -> assertThat(violation).contains("violating.billing.control.Ledger uses "
							+ VIOLATING + ".ordering.boundary.Orders, the boundary of ordering"),
					(violation) -> assertThat(violation).contains("violating.ordering.boundary.OrdersPage uses "
							+ VIOLATING + ".shell.boundary.ShopPage, the boundary of shell"),
					(violation) -> assertThat(violation).contains("violating.billing.entity.Reminder is an entity and uses "
							+ VIOLATING + ".ordering.control.Shipping in the control of ordering"));
	}

	@Test
	void aLayoutComponentLendsItsBoundaryToOtherBoundaries() {
		assertThat(violations(Fullstack4jRules.componentsMeetThroughControlAndEntity(VIOLATING, Set.of("shell"))))
			.noneSatisfy((violation) -> assertThat(violation).contains("ShopPage"))
			.anySatisfy((violation) -> assertThat(violation).contains("the boundary of ordering"));
	}

	@Test
	void theBoundaryIsTheEntryPoint() {
		assertThat(violations(Fullstack4jRules.theBoundaryIsTheEntryPoint(VIOLATING)))
			.satisfiesExactlyInAnyOrder(
					(violation) -> assertThat(violation).contains("violating.ordering.control.Shipping.ship(java.lang.String) "
							+ "is annotated with @Transactional, which belongs in the boundary"),
					(violation) -> assertThat(violation).contains("violating.billing.control.Ledger.on(")
						.contains("is annotated with @ApplicationModuleListener, which belongs in the boundary"));
	}

	@Test
	void persistenceLivesInTheEntity() {
		assertThat(violations(Fullstack4jRules.persistenceLivesInTheEntity(VIOLATING)))
			.satisfiesExactlyInAnyOrder((violation) -> assertThat(violation).contains("violating.billing.boundary.Note>"),
					(violation) -> assertThat(violation).contains("violating.billing.control.Payment>"));
	}

	@Test
	void wicketComponentsLiveInTheBoundary() {
		assertThat(violations(Fullstack4jRules.wicketComponentsLiveInTheBoundary(VIOLATING)))
			.satisfiesExactly((violation) -> assertThat(violation)
				.contains("violating.billing.control.InvoicePanel is a Wicket component outside the boundary of billing"));
	}

	@Test
	void wicketComponentsReachDataThroughAFacade() {
		assertThat(violations(Fullstack4jRules.wicketComponentsReachDataThroughAFacade()))
			.isNotEmpty()
			.allSatisfy((violation) -> assertThat(violation).contains("violating.ordering.boundary.OrdersPage"))
			.anySatisfy((violation) -> assertThat(violation).contains("violating.ordering.boundary.OrdersPage.repository")
				.contains("OrderRepository"));
	}

	@Test
	void listenersHearRecords() {
		assertThat(violations(Fullstack4jRules.listenersHearRecords()))
			.satisfiesExactlyInAnyOrder(
					(violation) -> assertThat(violation).contains("Cancellations.on(")
						.contains("listens to " + VIOLATING + ".ordering.entity.OrderCancelled, which isn't a record"),
					(violation) -> assertThat(violation).contains("Invoices.onRaised(")
						.contains("listens to " + VIOLATING + ".billing.entity.Invoice, which is a document"));
	}

	@Test
	void onlyTheOwningComponentCreatesItsEvents() {
		assertThat(violations(Fullstack4jRules.onlyTheOwningComponentCreatesItsEvents(VIOLATING)))
			.satisfiesExactly((violation) -> assertThat(violation).contains("Invoices.pretendShipped(")
				.contains("creates " + VIOLATING + ".ordering.entity.OrderShipped, an event of ordering"));
	}

	@Test
	void wicketComponentsHoldNoPersistentObjects() {
		assertThat(violations(Fullstack4jRules.wicketComponentsHoldNoPersistentObjects()))
			.satisfiesExactlyInAnyOrder(
					(violation) -> assertThat(violation).contains("violating.ordering.boundary.OrdersPage.lastShipped>"),
					// a document captured by an anonymous component ends up in a field, too
					(violation) -> assertThat(violation).contains("violating.ordering.boundary.OrdersPage$1.val$first>"));
	}

	@Test
	void wicketComponentsAreNotSpringBeans() {
		assertThat(violations(Fullstack4jRules.wicketComponentsAreNotSpringBeans()))
			.satisfiesExactlyInAnyOrder(
					(violation) -> assertThat(violation)
						.contains("violating.billing.control.InvoicePanel is annotated with @Component"),
					(violation) -> assertThat(violation)
						.contains("violating.billing.boundary.InvoicesPage.refresh() is annotated with @Transactional"));
	}

	@Test
	void facadeMethodsHaveACaller() {
		assertThat(violations(Fullstack4jRules.facadeMethodsHaveACaller(VIOLATING)))
			.anySatisfy((violation) -> assertThat(violation).contains("violating.ordering.boundary.Orders.archive(")
				.contains("is a public method of the facade Orders that nothing calls"))
			.noneSatisfy((violation) -> assertThat(violation).contains("Invoices.on("));
	}

	@Test
	void sampleDataStaysInTests() {
		assertThat(violations(Fullstack4jRules.sampleDataStaysInTests()))
			.anySatisfy((violation) -> assertThat(violation).contains("violating.billing.control.SampleInvoices")
				.contains("net.datafaker.Faker"));
	}

	@Test
	void checksTheApplicationsPackage() {
		assertThat(Fullstack4jRules.builder(ShopApplication.class).build().namespace()).isEqualTo(CONFORMING);
	}

	static List<String> violations(ArchRule rule) {
		return violations(rule, classesIn(VIOLATING));
	}

	static List<String> violations(ArchRule rule, JavaClasses classes) {
		return rule.evaluate(classes).getFailureReport().getDetails();
	}

	static JavaClasses classesIn(String application) {
		return new ClassFileImporter().importPackages(application);
	}
}
