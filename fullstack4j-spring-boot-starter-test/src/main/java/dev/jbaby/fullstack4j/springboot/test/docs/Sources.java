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
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/**
 * What the system document is made of, read from the project: the briefs in {@code docs/briefs},
 * the system doc in the root package's {@code package-info.java}, and each business component's
 * spec in its own.
 *
 * @author Daniel Bartl
 */
final class Sources {

	private static final Pattern APPLICATION = Pattern.compile("@SpringBootApplication\\b");

	private static final Pattern PACKAGE = Pattern.compile("(?m)^package\\s+([\\w.]+)\\s*;");

	private static final Pattern CLASS = Pattern.compile("(?m)^public\\s+(?:final\\s+)?class\\s+(\\w+)");

	private static final Pattern REQUIREMENT = Pattern.compile("^-\\s*(R\\d+\\.\\d+)\\s*[—–-]\\s*(.*)$");

	private static final Pattern LAYOUT = Pattern
		.compile("(?m)^@(?:[\\w.]+\\.)?NamedInterface\\((?:(?:value|name)\\s*=\\s*)?\\{?\\s*\"layout\"");

	private static final Pattern GROUP = Pattern.compile("^###\\s*(R\\d+)\\s*:?\\s*(.*)$");

	private static final Pattern CAPABILITY = Pattern
		.compile("^\\d+\\.\\s*`([\\w-]+)`\\s*[—–-]\\s*(new|existing|extends)\\s*[—–-]\\s*(.*)$");

	final Path project;

	final String basePackage;

	final String applicationClass;

	final Markdown system;

	final Markdown systemBrief;

	final Map<String, Component> components = new LinkedHashMap<>();

	private Sources(Path project, String basePackage, String applicationClass, Markdown system, Markdown systemBrief) {
		this.project = project;
		this.basePackage = basePackage;
		this.applicationClass = applicationClass;
		this.system = system;
		this.systemBrief = systemBrief;
	}

	static Sources of(Path project) {
		Path main = project.resolve("src/main/java");
		Path applicationFile = findApplication(main);
		String source = text(applicationFile);
		String basePackage = match(PACKAGE, source).orElse("");
		String applicationClass = basePackage + "." + match(CLASS, source)
			.orElse(applicationFile.getFileName().toString().replace(".java", ""));
		Path base = applicationFile.getParent();
		Path briefs = project.resolve(SystemDocument.BRIEFS);
		Sources sources = new Sources(project, basePackage, applicationClass,
				Markdown.parse(javadoc(base.resolve("package-info.java"))),
				Markdown.parse(readIfExists(briefs.resolve("system-brief.md"))));
		for (Capability capability : sources.capabilities()) {
			sources.component(capability.name());
		}
		try (Stream<Path> packages = Files.list(base)) {
			packages.filter(Files::isDirectory).filter(Sources::holdsCode).sorted().forEach((dir) -> {
				Component component = sources.component(dir.getFileName().toString());
				component.packageDirectory = dir;
				component.spec = Markdown.parse(javadoc(dir.resolve("package-info.java")));
			});
		}
		catch (IOException ex) {
			throw new UncheckedIOException(ex);
		}
		if (Files.isDirectory(briefs)) {
			try (Stream<Path> files = Files.list(briefs)) {
				files.filter((file) -> file.getFileName().toString().endsWith("-brief.md"))
					.filter((file) -> !file.getFileName().toString().equals("system-brief.md"))
					.sorted()
					.forEach((file) -> {
						String name = file.getFileName().toString().replace("-brief.md", "");
						String component = name.contains("-") ? name.substring(0, name.indexOf('-')) : name;
						sources.component(component).briefs.put(file.getFileName().toString(),
								Markdown.parse(text(file)));
					});
			}
			catch (IOException ex) {
				throw new UncheckedIOException(ex);
			}
		}
		return sources;
	}

	/** Whether there is a Java file in or below the directory: {@code git mv} leaves empty ones behind. */
	private static boolean holdsCode(Path directory) {
		try (Stream<Path> files = Files.walk(directory)) {
			return files.anyMatch((file) -> file.toString().endsWith(".java"));
		}
		catch (IOException ex) {
			throw new UncheckedIOException(ex);
		}
	}

	private Component component(String name) {
		return this.components.computeIfAbsent(name, Component::new);
	}

	/** The system brief's capabilities, in its order. */
	List<Capability> capabilities() {
		List<Capability> capabilities = new ArrayList<>();
		for (String line : this.systemBrief.section("Capabilities").split("\n")) {
			Matcher matcher = CAPABILITY.matcher(line.strip());
			if (matcher.matches()) {
				capabilities.add(new Capability(matcher.group(1), matcher.group(2), matcher.group(3)));
			}
		}
		return capabilities;
	}

	String systemName() {
		String title = this.systemBrief.title();
		if (title != null) {
			return title.replaceAll("\\s*[—–-]\\s*system brief\\s*$", "").strip();
		}
		return (this.system.title() != null) ? this.system.title() : this.basePackage;
	}

	private static Path findApplication(Path main) {
		try (Stream<Path> files = Files.walk(main)) {
			return files.filter((file) -> file.toString().endsWith(".java"))
				.filter((file) -> APPLICATION.matcher(text(file)).find())
				.findFirst()
				.orElseThrow(() -> new IllegalStateException("No @SpringBootApplication class in " + main));
		}
		catch (IOException ex) {
			throw new UncheckedIOException(ex);
		}
	}

	/**
	 * The doc comment of a {@code package-info.java} as Markdown: its {@code ///} lines without the slashes, or
	 * else its classic {@code /** … *\/} comment, with {@code {@code x}} written as {@code `x`}.
	 */
	static String javadoc(Path packageInfo) {
		String source = readIfExists(packageInfo);
		StringBuilder markdown = new StringBuilder();
		for (String line : source.split("\n")) {
			String stripped = line.strip();
			if (stripped.startsWith("///")) {
				String text = stripped.substring(3);
				markdown.append(text.startsWith(" ") ? text.substring(1) : text).append('\n');
			}
		}
		if (markdown.isEmpty()) {
			Matcher classic = CLASSIC_JAVADOC.matcher(source);
			if (classic.find()) {
				for (String line : classic.group(1).split("\n")) {
					String text = line.strip().replaceFirst("^\\*\\s?", "");
					markdown.append(text.replaceAll("\\{@(?:code|link|literal)\\s+([^}]*)}", "`$1`")).append('\n');
				}
			}
		}
		return markdown.toString();
	}

	private static final Pattern CLASSIC_JAVADOC = Pattern.compile("(?s)/\\*\\*(.*?)\\*/");

	private static Optional<String> match(Pattern pattern, String text) {
		Matcher matcher = pattern.matcher(text);
		return matcher.find() ? Optional.of(matcher.group(1)) : Optional.empty();
	}

	static String text(Path file) {
		try {
			return Files.readString(file);
		}
		catch (IOException ex) {
			throw new UncheckedIOException(ex);
		}
	}

	static String readIfExists(Path file) {
		return Files.isRegularFile(file) ? text(file) : "";
	}

	/**
	 * A capability as the system brief lists it.
	 */
	record Capability(String name, String kind, String text) {
	}

	/**
	 * A business component: what the system brief, its briefs and its spec say about it.
	 */
	static final class Component {

		final String name;

		Path packageDirectory;

		Markdown spec = Markdown.parse("");

		final Map<String, Markdown> briefs = new LinkedHashMap<>();

		Component(String name) {
			this.name = name;
		}

		boolean exists() {
			return this.packageDirectory != null;
		}

		/** Whether its boundary is exposed as {@code @NamedInterface("layout")}, for other components' pages. */
		boolean exposesLayout() {
			return exists() && LAYOUT
				.matcher(readIfExists(this.packageDirectory.resolve("boundary").resolve("package-info.java")))
				.find();
		}

		/** The requirement groups of the spec, with their requirements. */
		List<Group> requirements() {
			List<Group> groups = new ArrayList<>();
			Group group = null;
			Requirement last = null;
			for (String line : this.spec.section("Requirements").split("\n")) {
				Matcher heading = GROUP.matcher(line.strip());
				Matcher requirement = REQUIREMENT.matcher(line.strip());
				if (heading.matches()) {
					group = new Group(heading.group(1), heading.group(2), new ArrayList<>());
					groups.add(group);
					last = null;
				}
				else if (requirement.matches()) {
					if (group == null) {
						group = new Group("", "", new ArrayList<>());
						groups.add(group);
					}
					last = new Requirement(requirement.group(1), new StringBuilder(requirement.group(2)));
					group.requirements().add(last);
				}
				else if (last != null && !line.isBlank() && !line.strip().startsWith("- ")
						&& !line.strip().startsWith("#")) {
					// a wrapped line, indented or not, until the next item, heading or blank line
					last.text().append(' ').append(line.strip());
				}
				else if (!line.isBlank()) {
					last = null;
				}
			}
			return groups;
		}

		/** The classes in the component's boundary, control or entity. */
		List<String> classes(String layer) {
			if (this.packageDirectory == null || !Files.isDirectory(this.packageDirectory.resolve(layer))) {
				return List.of();
			}
			try (Stream<Path> files = Files.list(this.packageDirectory.resolve(layer))) {
				return files.map((file) -> file.getFileName().toString())
					.filter((file) -> file.endsWith(".java") && !file.equals("package-info.java"))
					.map((file) -> file.substring(0, file.length() - ".java".length()))
					.sorted()
					.toList();
			}
			catch (IOException ex) {
				throw new UncheckedIOException(ex);
			}
		}

	}

	/**
	 * A group of requirements, such as {@code R2: Add a category}.
	 */
	record Group(String id, String title, List<Requirement> requirements) {
	}

	/**
	 * One requirement, such as {@code R2.3}, in EARS.
	 */
	record Requirement(String id, StringBuilder text) {
	}

	/**
	 * A Markdown document split into its title, its quote and its level-two sections.
	 */
	record Markdown(String title, String quote, Map<String, String> sections, String text) {

		static Markdown parse(String text) {
			String title = null;
			StringBuilder quote = new StringBuilder();
			Map<String, String> sections = new LinkedHashMap<>();
			String section = null;
			StringBuilder body = new StringBuilder();
			for (String line : text.split("\n")) {
				if (line.startsWith("# ") && title == null && section == null) {
					title = line.substring(2).strip();
				}
				else if (line.startsWith("> ") && section == null) {
					quote.append(line.substring(2).strip()).append(' ');
				}
				else if (line.startsWith("## ")) {
					if (section != null) {
						sections.put(section, body.toString().strip());
					}
					section = line.substring(3).strip();
					body.setLength(0);
				}
				else if (section != null) {
					body.append(line).append('\n');
				}
			}
			if (section != null) {
				sections.put(section, body.toString().strip());
			}
			return new Markdown(title, quote.toString().strip(), sections, text);
		}

		String section(String name) {
			return this.sections.getOrDefault(name, "");
		}

		boolean isEmpty() {
			return this.text.isBlank();
		}

	}

}
