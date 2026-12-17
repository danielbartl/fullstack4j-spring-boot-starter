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
package dev.jbaby.fullstack4j.springboot.test.rules.conforming.billing.boundary;

import java.util.List;

import dev.jbaby.fullstack4j.springboot.test.rules.conforming.billing.control.Ledger;
import dev.jbaby.fullstack4j.springboot.test.rules.conforming.billing.entity.Invoice;
import dev.jbaby.fullstack4j.springboot.test.rules.conforming.ordering.entity.OrderShipped;
import org.springframework.modulith.events.ApplicationModuleListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

// an event from another component enters here, like a request from a page
@Component
public class Invoices {

	private final Ledger ledger;

	Invoices(Ledger ledger) {
		this.ledger = ledger;
	}

	@ApplicationModuleListener
	void on(OrderShipped event) {
		this.ledger.raise(event);
	}

	@Transactional(readOnly = true)
	public List<Invoice> all() {
		return this.ledger.all();
	}
}
