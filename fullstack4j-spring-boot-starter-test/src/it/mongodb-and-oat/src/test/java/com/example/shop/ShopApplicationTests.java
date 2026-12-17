package com.example.shop;

import java.time.Duration;

import com.example.shop.billing.boundary.InvoicesPage;
import com.example.shop.billing.entity.InvoiceRepository;
import com.example.shop.ordering.boundary.Orders;
import com.example.shop.ordering.boundary.OrdersPage;
import com.example.shop.ordering.entity.OrderRepository;
import dev.jbaby.fullstack4j.springboot.test.MongoDbReplicaSetConfiguration;
import dev.jbaby.wicket.oat.components.OatEmptyState;
import dev.jbaby.wicket.springboot.test.WicketTest;
import dev.jbaby.wicket.testkit.WicketTestkit;
import org.apache.wicket.util.tester.WicketTester;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Import;

import static dev.jbaby.wicket.testkit.locator.Locator.locate;
import static org.awaitility.Awaitility.await;

@WicketTest
@Import(MongoDbReplicaSetConfiguration.class)
class ShopApplicationTests {

	@Autowired
	Orders orders;

	@Autowired
	OrderRepository orderRepository;

	@Autowired
	InvoiceRepository invoiceRepository;

	@BeforeEach
	void startEmpty() {
		orderRepository.deleteAll();
		invoiceRepository.deleteAll();
	}

	@Test
	void showsAnEmptyStateWithoutInvoices(WicketTester tester) {
		tester.startPage(InvoicesPage.class);
		tester.assertRenderedPage(InvoicesPage.class);
		WicketTestkit.of(tester).assertVisible(locate(OatEmptyState.class));
		tester.assertContains("No invoices yet");
	}

	@Test
	void placingAnOrderRaisesAnInvoiceThatThePageLists(WicketTester tester) {
		orders.place("ACME", 42);

		await().atMost(Duration.ofSeconds(10)).until(() -> invoiceRepository.count() == 1);
		tester.startPage(InvoicesPage.class);
		tester.assertContains("ACME");
		tester.assertContains("42");
	}

	@Test
	void mountsEachComponentsPages(WicketTester tester) {
		tester.executeUrl("orders");
		tester.assertRenderedPage(OrdersPage.class);
	}
}
