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

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CopyOnWriteArrayList;

import org.junit.platform.engine.TestExecutionResult;
import org.junit.platform.engine.TestSource;
import org.junit.platform.engine.support.descriptor.ClassSource;
import org.junit.platform.engine.support.descriptor.MethodSource;
import org.junit.platform.launcher.TestExecutionListener;
import org.junit.platform.launcher.TestIdentifier;
import org.junit.platform.launcher.TestPlan;

/**
 * Builds the {@link SystemDocument} at the end of a test run started with
 * {@code -Dfullstack4j.docs}, such as {@code ./mvnw verify -Dfullstack4j.docs}, from the outcome of
 * every test that ran. JUnit finds it on the test classpath; without the property it does nothing.
 *
 * @author Daniel Bartl
 */
public class DocumentListener implements TestExecutionListener {

	private final List<Outcome> outcomes = new CopyOnWriteArrayList<>();

	private volatile TestPlan plan;

	@Override
	public void testPlanExecutionStarted(TestPlan plan) {
		if (!SystemDocument.isRequested()) {
			return;
		}
		this.plan = plan;
		this.outcomes.clear();
		try {
			// the tour adds to it during the run
			Files.deleteIfExists(SystemDocument.DIRECTORY.resolve(SystemDocument.SCREENS_LIST));
		}
		catch (IOException ex) {
			throw new UncheckedIOException(ex);
		}
	}

	@Override
	public void executionFinished(TestIdentifier test, TestExecutionResult result) {
		if (this.plan == null || !test.isTest()) {
			return;
		}
		StringBuilder names = new StringBuilder();
		String className = null;
		for (TestIdentifier current = test; current != null; current = this.plan.getParent(current).orElse(null)) {
			names.append(current.getDisplayName()).append('\n');
			if (className == null) {
				className = classOf(current.getSource());
			}
		}
		this.outcomes.add(new Outcome(className, test.getDisplayName(), names.toString(),
				Outcome.Status.of(result.getStatus())));
	}

	@Override
	public void testPlanExecutionFinished(TestPlan plan) {
		if (this.plan == null) {
			return;
		}
		Path index = SystemDocument.of(Path.of("")).outcomes(this.outcomes).write();
		System.out.println("[fullstack4j] The system document is at " + index.toAbsolutePath().normalize().toUri());
		this.plan = null;
	}

	private static String classOf(Optional<TestSource> source) {
		return source.map((it) -> switch (it) {
			case MethodSource method -> method.getClassName();
			case ClassSource type -> type.getClassName();
			default -> null;
		}).orElse(null);
	}

}
