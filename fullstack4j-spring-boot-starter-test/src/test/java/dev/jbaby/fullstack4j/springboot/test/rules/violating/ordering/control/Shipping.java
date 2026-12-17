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
package dev.jbaby.fullstack4j.springboot.test.rules.violating.ordering.control;

import dev.jbaby.fullstack4j.springboot.test.rules.violating.ordering.boundary.OrdersPage;
import dev.jbaby.fullstack4j.springboot.test.rules.violating.ordering.entity.OrderShipped;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class Shipping {

	private final ApplicationEventPublisher events;

	Shipping(ApplicationEventPublisher events) {
		this.events = events;
	}

	// a transaction in control
	@Transactional
	public void ship(String id) {
		this.events.publishEvent(new OrderShipped(id));
	}

	// control using its own boundary
	public Class<OrdersPage> page() {
		return OrdersPage.class;
	}
}
