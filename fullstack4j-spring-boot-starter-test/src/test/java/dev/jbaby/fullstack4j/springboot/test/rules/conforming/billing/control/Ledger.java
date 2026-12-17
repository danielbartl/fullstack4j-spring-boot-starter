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
package dev.jbaby.fullstack4j.springboot.test.rules.conforming.billing.control;

import java.util.List;

import dev.jbaby.fullstack4j.springboot.test.rules.conforming.billing.entity.Invoice;
import dev.jbaby.fullstack4j.springboot.test.rules.conforming.billing.entity.InvoiceRepository;
import dev.jbaby.fullstack4j.springboot.test.rules.conforming.ordering.control.OrderBook;
import dev.jbaby.fullstack4j.springboot.test.rules.conforming.ordering.entity.OpenOrder;
import dev.jbaby.fullstack4j.springboot.test.rules.conforming.ordering.entity.OrderShipped;
import org.springframework.stereotype.Component;

@Component
public class Ledger {

	private final InvoiceRepository repository;

	private final OrderBook orders;

	Ledger(InvoiceRepository repository, OrderBook orders) {
		this.repository = repository;
		this.orders = orders;
	}

	public void raise(OrderShipped event) {
		if (!this.repository.existsByOrderId(event.orderId())) {
			this.repository.save(Invoice.raisedFor(event));
		}
	}

	public List<Invoice> all() {
		return this.repository.findAll();
	}

	// another component's control, called directly
	public List<OpenOrder> notYetInvoiced(String customer) {
		return this.orders.forCustomer(customer);
	}
}
