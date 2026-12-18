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

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Settings of the {@link net.datafaker.Faker} bean.
 *
 * @author Daniel Bartl
 */
@ConfigurationProperties("fullstack4j.faker")
public class FakerProperties {

	/**
	 * The seed of the values the Faker bean generates: the same seed gives the same sample data on
	 * every run, so screenshots compare between builds.
	 */
	private long seed = 42;

	/**
	 * The language of the generated names, addresses and texts, as a language tag such as en or de.
	 * The application's own sample-data YAML files are read for it.
	 */
	private String locale = "en";

	public long getSeed() {
		return this.seed;
	}

	public void setSeed(long seed) {
		this.seed = seed;
	}

	public String getLocale() {
		return this.locale;
	}

	public void setLocale(String locale) {
		this.locale = locale;
	}

}
