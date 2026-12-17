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
package dev.jbaby.fullstack4j.springboot.test.rules.conforming.ordering.boundary;

import java.util.List;

import dev.jbaby.fullstack4j.springboot.test.rules.conforming.ordering.control.OrderBook;
import dev.jbaby.fullstack4j.springboot.test.rules.conforming.ordering.entity.OpenOrder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

// the pages' facade: one transaction per use case
@Component
@Transactional
public class Orders {

	private final OrderBook book;

	Orders(OrderBook book) {
		this.book = book;
	}

	public List<OpenOrder> open() {
		return this.book.open();
	}

	public void ship(String id) {
		this.book.ship(id);
	}
}
