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
package dev.jbaby.fullstack4j.springboot.test.rules.conforming.billing.entity;

import dev.jbaby.fullstack4j.springboot.test.rules.conforming.ordering.entity.OrderShipped;
import dev.jbaby.fullstack4j.springboot.test.rules.conforming.ordering.entity.OrderStatus;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

// an entity may use other components' entities
@Document
public record Invoice(@Id String id, String orderId, OrderStatus status) {

	public static Invoice raisedFor(OrderShipped event) {
		return new Invoice(null, event.orderId(), event.status());
	}
}
