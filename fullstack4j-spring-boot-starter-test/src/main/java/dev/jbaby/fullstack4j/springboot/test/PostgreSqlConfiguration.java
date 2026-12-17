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
package dev.jbaby.fullstack4j.springboot.test;

import org.testcontainers.postgresql.PostgreSQLContainer;
import org.testcontainers.utility.DockerImageName;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.springframework.core.env.Environment;

/**
 * A real PostgreSQL in Docker for the JPA add-on, connected to the application through
 * {@link ServiceConnection @ServiceConnection}. It needs {@code testcontainers-postgresql} in test
 * scope.
 * <p>
 * Import it into tests, and into the application started for development from the test classpath:
 * </p>
 * <pre class="code">
 * &#064;WicketTest
 * &#064;Import(PostgreSqlConfiguration.class)
 * class OrdersPageTests { ... }
 *
 * public static void main(String[] args) {
 *     SpringApplication.from(ShopApplication::main)
 *         .with(PostgreSqlConfiguration.class)
 *         .run(args);
 * }
 * </pre>
 * <p>
 * Spring keeps test contexts cached, so all tests sharing a context share one container. The
 * container runs {@value #DEFAULT_IMAGE}; set {@value #IMAGE_PROPERTY} to run another image, for
 * example as the environment variable {@code FULLSTACK4J_TEST_POSTGRESQL_IMAGE}. The schema is the
 * application's: create it with Flyway or Liquibase, as in production.
 * </p>
 *
 * @author Daniel Bartl
 */
@TestConfiguration(proxyBeanMethods = false)
public class PostgreSqlConfiguration {

	/**
	 * The image the container runs unless {@value #IMAGE_PROPERTY} names another.
	 */
	public static final String DEFAULT_IMAGE = "postgres:18";

	/**
	 * The property naming the PostgreSQL image to run instead of {@value #DEFAULT_IMAGE}.
	 */
	public static final String IMAGE_PROPERTY = "fullstack4j.test.postgresql.image";

	/**
	 * Creates the configuration. Spring does that, for {@code @Import} and
	 * {@code SpringApplication.from(...).with(...)}.
	 */
	public PostgreSqlConfiguration() {
	}

	@Bean
	@ServiceConnection
	PostgreSQLContainer postgreSqlContainer(Environment environment) {
		String image = environment.getProperty(IMAGE_PROPERTY, DEFAULT_IMAGE);
		return new PostgreSQLContainer(DockerImageName.parse(image).asCompatibleSubstituteFor("postgres"));
	}
}
