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

import org.apache.wicket.protocol.http.WebApplication;

/**
 * Where a business component's pages live. Each component's boundary contributes one as a Spring
 * bean, and the starter calls every one once Wicket has initialised the application:
 * <pre class="code">
 * &#064;Component
 * class OrderMounts implements WicketMounts {
 *
 *     &#064;Override
 *     public void mount(WebApplication application) {
 *         application.mountPage("/orders", OrdersPage.class);
 *         application.mountPage("/orders/${id}", OrderPage.class);
 *     }
 * }
 * </pre>
 * <p>
 * The application's {@code WebApplication} then mounts nothing itself and depends on no component's
 * pages, which stay hidden from the rest of the application: Spring Modulith checks the
 * application's root package, too. Beans that implement {@link org.springframework.core.Ordered} or
 * carry {@code @Order} are called in that order.
 * </p>
 *
 * @author Daniel Bartl
 */
@FunctionalInterface
public interface WicketMounts {

	/**
	 * Mounts the component's pages and resources.
	 * @param application the initialised Wicket application
	 */
	void mount(WebApplication application);
}
