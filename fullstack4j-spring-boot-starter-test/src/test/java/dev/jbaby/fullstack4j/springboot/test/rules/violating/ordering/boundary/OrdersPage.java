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
package dev.jbaby.fullstack4j.springboot.test.rules.violating.ordering.boundary;

import dev.jbaby.fullstack4j.springboot.test.rules.violating.ordering.entity.Order;
import dev.jbaby.fullstack4j.springboot.test.rules.violating.ordering.entity.OrderRepository;
import dev.jbaby.fullstack4j.springboot.test.rules.violating.shell.boundary.ShopPage;
import org.apache.wicket.markup.html.basic.Label;
import org.apache.wicket.spring.injection.annot.SpringBean;

// extends another component's boundary that no one named a layout
public class OrdersPage extends ShopPage {

	// a repository instead of the facade
	@SpringBean
	private OrderRepository repository;

	// a document kept in the page between requests
	private Order lastShipped;

	public OrdersPage() {
		Order first = this.repository.findAll().get(0);
		// a document captured by an anonymous component
		add(new Label("customer", first.customer()) {
			@Override
			protected void onConfigure() {
				super.onConfigure();
				setVisible(first.id() != null);
			}
		});
	}
}
