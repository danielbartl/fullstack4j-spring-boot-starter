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

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import dev.jbaby.fullstack4j.springboot.test.docs.Sources.Component;
import dev.jbaby.fullstack4j.springboot.test.docs.Sources.Markdown;

/**
 * Who does what: the actors, the capabilities each of them uses, what a capability offers, and the
 * external systems it relies on. It says what the briefs state and guesses nothing: a brief names
 * the actors of a capability, not of each of its use cases, so that is what an actor is linked to.
 *
 * @author Daniel Bartl
 */
final class UseCases {

	// "- primary: a manager — decides the leave requests of their team"
	private static final Pattern ACTOR = Pattern
		.compile("^[-*]\\s*(primary|supporting|external)\\s*:\\s*(.+)$", Pattern.CASE_INSENSITIVE);

	// what an actor does follows a dash, or a semicolon
	private static final Pattern DETAIL = Pattern.compile("\\s+[—–-]\\s+|\\s*;\\s*");

	private static final Pattern ARTICLE = Pattern.compile("^(?:an?|the)\\s+", Pattern.CASE_INSENSITIVE);

	// "1. `lend-item` — the librarian lends an item": a verb and a noun, so never a capability's name
	private static final Pattern STEP = Pattern.compile("`([a-z0-9]+(?:-[a-z0-9]+)+)`\\s*[—–-]");

	// "- `place-order`: take an order", of a spec
	private static final Pattern OPERATION = Pattern.compile("(?m)^[-*]\\s*`([a-z0-9]+(?:-[a-z0-9]+)*)`");

	private static final Pattern NAME = Pattern.compile("`([a-z0-9]+(?:-[a-z0-9]+)+)`");

	private final List<Area> areas;

	private UseCases(List<Area> areas) {
		this.areas = areas;
	}

	static UseCases of(Sources sources, List<Component> capabilities) {
		Names actors = new Names();
		Names systems = new Names();
		for (Entry entry : entries(sources.systemBrief)) {
			(entry.kind().equals("external") ? systems : actors).add(entry.name());
		}
		List<Area> areas = new ArrayList<>();
		for (Component component : capabilities) {
			Set<String> uses = new LinkedHashSet<>();
			Set<String> reliesOn = new LinkedHashSet<>();
			for (Markdown brief : component.briefs.values()) {
				for (Entry entry : entries(brief)) {
					if (entry.kind().equals("primary")) {
						uses.addAll(actors.resolve(entry.name()));
					}
					else if (entry.detail().toLowerCase(Locale.ROOT).startsWith("external")) {
						reliesOn.addAll(systems.resolve(entry.name()));
					}
				}
			}
			if (uses.isEmpty()) {
				// the system brief's line starts with the actor: "a customer orders widgets; the system …"
				sources.capabilities().stream()
					.filter((capability) -> capability.name().equals(component.name))
					.forEach((capability) -> uses.addAll(actors.in(capability.text().split(";")[0])));
			}
			sources.systemBrief.section("Interactions").lines()
				.filter((line) -> line.contains("`" + component.name + "` relies on"))
				.forEach((line) -> reliesOn.addAll(systems.in(line)));
			areas.add(new Area(component, useCases(component), uses, reliesOn));
		}
		return new UseCases(areas);
	}

	/**
	 * What a brief lets its actors do, each planned until the spec names it too. Operations only the spec names
	 * are left out, as they are mostly there for other components; without a brief, they are all there is.
	 */
	private static List<UseCase> useCases(Component component) {
		Set<String> specified = names(OPERATION, component.spec.section("Operations"));
		Set<String> briefed = new LinkedHashSet<>();
		for (Markdown brief : component.briefs.values()) {
			briefed.addAll(names(STEP, brief.section("Main scenario")));
			brief.section("Capability").lines().filter((line) -> line.strip().startsWith("- operations:"))
				.forEach((line) -> briefed.addAll(names(NAME, line)));
		}
		return (briefed.isEmpty() ? specified : briefed).stream()
			.map((name) -> new UseCase(words(name), specified.contains(name)))
			.toList();
	}

	private static Set<String> names(Pattern pattern, String text) {
		Set<String> names = new LinkedHashSet<>();
		Matcher matcher = pattern.matcher(text);
		while (matcher.find()) {
			names.add(matcher.group(1));
		}
		return names;
	}

	private static List<Entry> entries(Markdown brief) {
		List<Entry> entries = new ArrayList<>();
		for (String line : brief.section("Actors").split("\n")) {
			Matcher matcher = ACTOR.matcher(line.strip());
			if (matcher.matches()) {
				String[] parts = DETAIL.split(matcher.group(2).strip(), 2);
				String name = parts[0].replace("`", "").strip();
				if (!name.isEmpty() && !name.equalsIgnoreCase("none")) {
					entries.add(new Entry(matcher.group(1).toLowerCase(Locale.ROOT), name,
							(parts.length > 1) ? parts[1].strip() : ""));
				}
			}
		}
		return entries;
	}

	// place-order: Place order
	private static String words(String name) {
		return capitalized(name.replace('-', ' '));
	}

	private static String capitalized(String text) {
		return Character.toUpperCase(text.charAt(0)) + text.substring(1);
	}

	List<Area> areas() {
		return this.areas;
	}

	/** Only what one component offers, and to whom. */
	UseCases of(Component component) {
		return new UseCases(this.areas.stream().filter((area) -> area.component() == component).toList());
	}

	List<String> actors() {
		return distinct(this.areas.stream().map(Area::actors).toList());
	}

	List<String> systems() {
		return distinct(this.areas.stream().map(Area::systems).toList());
	}

	private static List<String> distinct(List<Set<String>> names) {
		return names.stream().flatMap(Collection::stream).distinct().toList();
	}

	/**
	 * A capability with what it offers, who uses it and which external systems it relies on.
	 */
	record Area(Component component, List<UseCase> useCases, Set<String> actors, Set<String> systems) {
	}

	/**
	 * Something a capability offers, and whether its spec says so already.
	 */
	record UseCase(String name, boolean specified) {
	}

	private record Entry(String kind, String name, String detail) {
	}

	/**
	 * Names as the briefs use them, each in one spelling: "a signed-in resident or administrator" means the
	 * resident and the administrator that the system brief introduced.
	 */
	private static final class Names {

		private final Map<String, String> labels = new LinkedHashMap<>();

		String add(String name) {
			String bare = ARTICLE.matcher(name).replaceFirst("");
			return this.labels.computeIfAbsent(bare.toLowerCase(Locale.ROOT), (key) -> capitalized(bare));
		}

		/** The known names the text mentions, or else the text as a new name. */
		Collection<String> resolve(String text) {
			Collection<String> known = in(text);
			return known.isEmpty() ? List.of(add(text)) : known;
		}

		/** The known names the text mentions, in the order they were introduced. */
		Collection<String> in(String text) {
			String rest = text.toLowerCase(Locale.ROOT);
			Set<String> found = new LinkedHashSet<>();
			// the longest first, so that "a power user" is no "user"
			for (String name : this.labels.keySet().stream()
				.sorted(Comparator.comparingInt(String::length).reversed()).toList()) {
				Matcher matcher = Pattern.compile("(?<![\\w-])" + Pattern.quote(name) + "s?(?![\\w-])").matcher(rest);
				if (matcher.find()) {
					found.add(name);
					rest = matcher.replaceAll("|");
				}
			}
			return this.labels.entrySet().stream().filter((entry) -> found.contains(entry.getKey()))
				.map(Map.Entry::getValue).collect(Collectors.toCollection(LinkedHashSet::new));
		}

	}

}
