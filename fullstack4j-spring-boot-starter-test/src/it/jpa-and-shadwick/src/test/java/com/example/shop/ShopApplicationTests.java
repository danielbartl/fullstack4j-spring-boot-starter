package com.example.shop;

import java.time.Duration;

import com.example.shop.billing.boundary.InvoicesPage;
import com.example.shop.billing.entity.InvoiceRepository;
import com.example.shop.ordering.boundary.Orders;
import com.example.shop.ordering.boundary.OrdersPage;
import com.example.shop.ordering.entity.OrderRepository;
import dev.jbaby.fullstack4j.springboot.test.PostgreSqlConfiguration;
import dev.jbaby.shadwick.components.SwCard;
import dev.jbaby.wicket.springboot.test.WicketTest;
import dev.jbaby.wicket.testkit.WicketTestkit;
import org.apache.wicket.util.tester.WicketTester;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.modulith.events.core.EventPublicationRegistry;

import static dev.jbaby.wicket.testkit.locator.Locator.locate;
import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

@WicketTest
@Import(PostgreSqlConfiguration.class)
class ShopApplicationTests {

	@Autowired
	Orders orders;

	@Autowired
	OrderRepository orderRepository;

	@Autowired
	InvoiceRepository invoiceRepository;

	@Autowired
	EventPublicationRegistry publications;

	@Autowired
	JdbcTemplate jdbc;

	@BeforeEach
	void startEmpty() {
		orderRepository.deleteAll();
		invoiceRepository.deleteAll();
	}

	@Test
	void placingAnOrderRaisesAnInvoiceThatThePageLists(WicketTester tester) {
		orders.place("ACME", 42);

		await().atMost(Duration.ofSeconds(10)).untilAsserted(() -> {
			assertThat(invoiceRepository.count()).isEqualTo(1);
			assertThat(publications.findIncompletePublications()).isEmpty();
		});
		tester.startPage(InvoicesPage.class);
		WicketTestkit.of(tester).assertVisible(locate(SwCard.class));
		tester.assertContains("ACME");
		tester.assertContains("42");
	}

	@Test
	void mountsEachComponentsPages(WicketTester tester) {
		tester.executeUrl("orders");
		tester.assertRenderedPage(OrdersPage.class);
	}

	@Test
	void runsPostgreSql18ByDefault() {
		assertThat(jdbc.queryForObject("show server_version", String.class)).startsWith("18.");
	}
}
