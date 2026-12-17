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
package dev.jbaby.fullstack4j.springboot.test.rules.conforming.ordering.control;

import java.time.Instant;
import java.util.List;

import dev.jbaby.fullstack4j.springboot.test.rules.conforming.ordering.entity.OpenOrder;
import dev.jbaby.fullstack4j.springboot.test.rules.conforming.ordering.entity.Order;
import dev.jbaby.fullstack4j.springboot.test.rules.conforming.ordering.entity.OrderRepository;
import dev.jbaby.fullstack4j.springboot.test.rules.conforming.ordering.entity.OrderShipped;
import dev.jbaby.fullstack4j.springboot.test.rules.conforming.ordering.entity.OrderStatus;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;

// what other components call: it runs in the caller's transaction
@Component
public class OrderBook {

	private final OrderRepository repository;

	private final ApplicationEventPublisher events;

	OrderBook(OrderRepository repository, ApplicationEventPublisher events) {
		this.repository = repository;
		this.events = events;
	}

	public List<OpenOrder> open() {
		return this.repository.findByShippedAtIsNull().stream().map(Order::toOpenOrder).toList();
	}

	public List<OpenOrder> forCustomer(String customer) {
		return open().stream().filter((order) -> order.customer().equals(customer)).toList();
	}

	public void ship(String id) {
		Order order = this.repository.findById(id).orElseThrow();
		this.repository.save(order.shippedAt(Instant.now()));
		this.events.publishEvent(new OrderShipped(id, OrderStatus.SHIPPED));
	}
}
