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
package dev.jbaby.fullstack4j.springboot.test.rules.violating.billing.control;

import org.apache.wicket.markup.html.panel.Panel;
import org.springframework.stereotype.Component;

// a Wicket component in control, and a Spring bean
@Component
public class InvoicePanel extends Panel {

	public InvoicePanel(String id) {
		super(id);
	}
}
