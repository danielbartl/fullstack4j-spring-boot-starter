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
package dev.jbaby.fullstack4j.springboot.test.sample;

import java.util.List;
import java.util.Locale;

import net.datafaker.Faker;
import org.junit.jupiter.api.Test;

import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Checks the {@link Faker} bean of {@link FakerAutoConfiguration}.
 *
 * @author Daniel Bartl
 */
class FakerAutoConfigurationTest {

	private final ApplicationContextRunner runner = new ApplicationContextRunner()
		.withConfiguration(AutoConfigurations.of(FakerAutoConfiguration.class));

	@Test
	void givenTheSameSeed_whenTwoApplicationsGenerateNames_thenTheNamesAreTheSame() {
		// given
		List<String> first = names(this.runner);

		// when
		List<String> second = names(this.runner);

		// then
		assertThat(second).isEqualTo(first);
	}

	@Test
	void givenAnotherSeed_whenNamesAreGenerated_thenTheyDiffer() {
		// given
		ApplicationContextRunner reseeded = this.runner.withPropertyValues("fullstack4j.faker.seed=7");

		// when
		List<String> names = names(reseeded);

		// then
		assertThat(names).isNotEqualTo(names(this.runner));
	}

	@Test
	void givenTheApplicationsWordsInFaker_whenOneIsResolved_thenItIsOneOfThem() {
		this.runner.run((context) -> {
			// given words in src/test/resources/faker/shop.yml

			// when
			String product = context.getBean(Faker.class).resolve("shop.product");

			// then
			assertThat(product).isIn("Widget", "Gadget", "Sprocket");
		});
	}

	@Test
	void givenGermanAndEnglishWords_whenAWordIsResolved_thenTheGermanFakerFindsTheEnglishWord() {
		this.runner.withPropertyValues("fullstack4j.faker.locale=de").run((context) -> {
			// given a German Faker and the words in src/test/resources/faker/shop.yml, written for en
			Faker faker = context.getBean(Faker.class);

			// when
			String product = faker.resolve("shop.product");

			// then
			assertThat(faker.getContext().getLocale()).isEqualTo(Locale.GERMAN);
			assertThat(product).isIn("Widget", "Gadget", "Sprocket");
		});
	}

	@Test
	void givenTheApplicationsOwnFaker_whenTheContextStarts_thenItIsTheOneUsed() {
		Faker own = new Faker();
		this.runner.withBean(Faker.class, () -> own).run((context) -> {
			// given the application's own bean

			// when
			Faker faker = context.getBean(Faker.class);

			// then
			assertThat(faker).isSameAs(own);
		});
	}

	private static List<String> names(ApplicationContextRunner runner) {
		String[] names = new String[3];
		runner.run((context) -> {
			Faker faker = context.getBean(Faker.class);
			for (int i = 0; i < names.length; i++) {
				names[i] = faker.name().fullName();
			}
		});
		return List.of(names);
	}

}
