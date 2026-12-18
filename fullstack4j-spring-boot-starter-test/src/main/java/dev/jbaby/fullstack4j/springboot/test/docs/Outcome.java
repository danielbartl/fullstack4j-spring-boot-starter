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
package dev.jbaby.fullstack4j.springboot.test.docs;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.junit.platform.engine.TestExecutionResult;

/**
 * How one test ended.
 *
 * @param className the test class, if JUnit knows it
 * @param displayName the test's display name
 * @param names the display names of the test and of everything around it, one per line; a
 * requirement id is in one of them, such as on the method of a parameterized test
 * @param status how it ended
 * @author Daniel Bartl
 */
public record Outcome(String className, String displayName, String names, Status status) {

	private static final Pattern REQUIREMENT = Pattern.compile("(?m)^(R\\d+\\.\\d+)\\b");

	/**
	 * Returns the id of the requirement the test proves, if its name starts with one.
	 * @return the id, such as {@code R2.3}, or {@code null}
	 */
	public String requirement() {
		Matcher matcher = REQUIREMENT.matcher(this.names);
		return matcher.find() ? matcher.group(1) : null;
	}

	/**
	 * Whether the test belongs to the given package or a package below it.
	 * @param packageName the package
	 * @return whether the test class is in it
	 */
	public boolean isIn(String packageName) {
		return this.className != null && this.className.startsWith(packageName + ".");
	}

	/**
	 * How a test ended.
	 */
	public enum Status {

		/** It passed. */
		PASSED,
		/** It failed. */
		FAILED,
		/** It was aborted, such as by an assumption. */
		ABORTED;

		static Status of(TestExecutionResult.Status status) {
			return switch (status) {
				case SUCCESSFUL -> PASSED;
				case FAILED -> FAILED;
				case ABORTED -> ABORTED;
			};
		}

	}

}
