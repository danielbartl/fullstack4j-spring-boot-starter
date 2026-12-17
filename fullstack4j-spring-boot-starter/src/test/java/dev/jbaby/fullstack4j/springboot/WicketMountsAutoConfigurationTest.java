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
package dev.jbaby.fullstack4j.springboot;

import java.util.ArrayList;
import java.util.List;

import org.apache.wicket.markup.html.WebPage;
import org.apache.wicket.protocol.http.WebApplication;
import org.apache.wicket.request.mapper.parameter.PageParameters;
import org.apache.wicket.util.tester.WicketTester;
import org.junit.jupiter.api.Test;

import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.test.context.runner.WebApplicationContextRunner;
import org.springframework.core.annotation.Order;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Checks that the starter mounts what each {@link WicketMounts} bean contributes.
 *
 * @author Daniel Bartl
 */
class WicketMountsAutoConfigurationTest {

	private final WebApplicationContextRunner contextRunner = new WebApplicationContextRunner()
		.withConfiguration(AutoConfigurations.of(WicketMountsAutoConfiguration.class))
		.withBean(TestApplication.class);

	@Test
	void mountsEveryContributionOnceWicketHasInitialisedTheApplication() {
		this.contextRunner.withBean("orders", WicketMounts.class, () -> (app) -> app.mountPage("/orders", OrdersPage.class))
			.withBean("invoices", WicketMounts.class, () -> (app) -> app.mountPage("/invoices", InvoicesPage.class))
			.run((context) -> {
				WicketTester tester = new WicketTester(context.getBean(TestApplication.class));
				try {
					assertThat(url(tester, OrdersPage.class)).endsWith("orders");
					assertThat(url(tester, InvoicesPage.class)).endsWith("invoices");
				}
				finally {
					tester.destroy();
				}
			});
	}

	@Test
	void callsTheContributionsInTheirOrder() {
		List<String> calls = new ArrayList<>();
		this.contextRunner.withBean(Second.class, () -> new Second(calls))
			.withBean(First.class, () -> new First(calls))
			.run((context) -> {
				WicketTester tester = new WicketTester(context.getBean(TestApplication.class));
				tester.destroy();
				assertThat(calls).containsExactly("first", "second");
			});
	}

	@Test
	void leavesPagesUnmountedWithoutContributions() {
		this.contextRunner.run((context) -> {
			WicketTester tester = new WicketTester(context.getBean(TestApplication.class));
			try {
				assertThat(url(tester, InvoicesPage.class)).contains("wicket/bookmarkable");
			}
			finally {
				tester.destroy();
			}
		});
	}

	private static String url(WicketTester tester, Class<? extends WebPage> page) {
		return tester.getRequestCycle().urlFor(page, new PageParameters()).toString();
	}

	public static class TestApplication extends WebApplication {

		@Override
		public Class<OrdersPage> getHomePage() {
			return OrdersPage.class;
		}
	}

	public static class OrdersPage extends WebPage {
	}

	public static class InvoicesPage extends WebPage {
	}

	@Order(1)
	record First(List<String> calls) implements WicketMounts {

		@Override
		public void mount(WebApplication application) {
			this.calls.add("first");
		}
	}

	@Order(2)
	record Second(List<String> calls) implements WicketMounts {

		@Override
		public void mount(WebApplication application) {
			this.calls.add("second");
		}
	}
}
