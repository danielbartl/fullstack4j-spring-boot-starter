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

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.Random;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import net.datafaker.Faker;

import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.core.io.Resource;
import org.springframework.core.io.ResourceLoader;
import org.springframework.core.io.support.ResourcePatternUtils;

/**
 * A {@link Faker} for sample data: the application's sketch, its screenshots and its development
 * database. It generates the same values on every run ({@code fullstack4j.faker.seed}), in the
 * application's language ({@code fullstack4j.faker.locale}), and knows the application's own words
 * from every {@code faker/*.yml} on the classpath, such as
 * {@code src/test/resources/faker/tickets.yml}:
 * <pre class="code">
 * en:
 *   faker:
 *     tickets:
 *       problem: ["Leaking tap in the kitchen", "Corridor light flickering"]
 * </pre>
 * <p>
 * read with {@code faker.resolve("tickets.problem")} or {@code faker.expression("#{tickets.problem}")}.
 * Each file is read for the language of its top-level key; English words also serve a Faker in
 * another language, which falls back to English.
 * The test starter brings Datafaker in test scope only, so it never ships; the fullstack4j rules fail
 * on main code that uses it. An application's own {@code Faker} bean replaces this one.
 * </p>
 *
 * @author Daniel Bartl
 */
@AutoConfiguration
@ConditionalOnClass(Faker.class)
@EnableConfigurationProperties(FakerProperties.class)
public final class FakerAutoConfiguration {

	/** Where the application's sample-data words are. */
	public static final String WORDS = "classpath*:faker/*.yml";

	@Bean
	@ConditionalOnMissingBean
	Faker faker(FakerProperties properties, ResourceLoader resourceLoader) throws IOException {
		Locale locale = Locale.forLanguageTag(properties.getLocale());
		Faker faker = new Faker(locale, new Random(properties.getSeed()));
		for (Resource words : ResourcePatternUtils.getResourcePatternResolver(resourceLoader).getResources(WORDS)) {
			faker.addUrl(languageOf(words, locale), words.getURL());
		}
		return faker;
	}

	// the language a words file is written for, its top-level key such as en: Datafaker falls back from
	// the Faker's language to English, so English words also serve a German Faker
	private static Locale languageOf(Resource words, Locale fallback) throws IOException {
		try (BufferedReader reader = new BufferedReader(
				new InputStreamReader(words.getInputStream(), StandardCharsets.UTF_8))) {
			for (String line = reader.readLine(); line != null; line = reader.readLine()) {
				Matcher key = TOP_LEVEL_KEY.matcher(line);
				if (key.matches()) {
					return Locale.forLanguageTag(key.group(1).replace('_', '-'));
				}
			}
		}
		return fallback;
	}

	private static final Pattern TOP_LEVEL_KEY = Pattern.compile("^([A-Za-z]{2,3}(?:[-_][A-Za-z0-9]+)?):\\s*(?:#.*)?$");

}
