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

import org.apache.wicket.Application;
import org.apache.wicket.IApplicationListener;
import org.apache.wicket.protocol.http.WebApplication;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.config.BeanPostProcessor;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.context.annotation.Bean;

/**
 * Calls every {@link WicketMounts} bean once the Wicket application has initialised.
 * <p>
 * The Wicket Spring Boot Starter creates the application as a Spring bean. A listener added to it
 * before Wicket initialises it runs right after the application's own {@code init()}, so a
 * component's mounts can rely on whatever {@code init()} installed.
 * </p>
 *
 * @author Daniel Bartl
 */
@AutoConfiguration
@ConditionalOnWebApplication(type = ConditionalOnWebApplication.Type.SERVLET)
public class WicketMountsAutoConfiguration {

	/**
	 * Creates the auto-configuration. Spring Boot does that.
	 */
	public WicketMountsAutoConfiguration() {
	}

	@Bean
	static BeanPostProcessor wicketMountsRegistrar(ObjectProvider<WicketMounts> mounts) {
		return new BeanPostProcessor() {
			@Override
			public Object postProcessAfterInitialization(Object bean, String beanName) {
				if (bean instanceof WebApplication application) {
					application.getApplicationListeners().add(new IApplicationListener() {
						@Override
						public void onAfterInitialized(Application initialised) {
							mounts.orderedStream().forEach((contribution) -> contribution.mount(application));
						}
					});
				}
				return bean;
			}
		};
	}
}
