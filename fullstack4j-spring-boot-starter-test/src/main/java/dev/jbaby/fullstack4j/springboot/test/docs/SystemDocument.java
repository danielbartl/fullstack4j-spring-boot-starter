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
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import org.commonmark.ext.gfm.tables.TablesExtension;
import org.commonmark.parser.Parser;
import org.commonmark.renderer.html.HtmlRenderer;

import dev.jbaby.fullstack4j.springboot.test.docs.Entities.Entity;
import dev.jbaby.fullstack4j.springboot.test.docs.Entities.Relation;
import dev.jbaby.fullstack4j.springboot.test.docs.Sources.Component;
import dev.jbaby.fullstack4j.springboot.test.docs.Sources.Group;
import dev.jbaby.fullstack4j.springboot.test.docs.Sources.Requirement;
import dev.jbaby.fullstack4j.springboot.test.sketch.ScreenTour;

/**
 * The system document: a static HTML site about the application, for the people who decide what it
 * does, the people who build it and the people who keep its architecture. It is built from what the
 * project already holds, and only from that:
 * <ul>
 * <li>the system brief and the capability briefs in {@code docs/briefs}: why the system exists, its
 * actors, its capabilities, its decisions;</li>
 * <li>the system doc in the root package's {@code package-info.java}, and each business component's
 * spec in its own: what each component promises, requirement by requirement;</li>
 * <li>the outcome of every test of the run: which requirements are proved;</li>
 * <li>Spring Modulith's model of the application: which components use which, and their events;</li>
 * <li>the entity classes of each component: what it keeps, and how that belongs together;</li>
 * <li>the {@link ScreenTour}'s screenshots, when the application has the screenshot add-on.</li>
 * </ul>
 * <p>
 * Before a component is built, it shows what its brief says and its sketch's screenshots; once it
 * is built, what its spec promises and which tests prove it. Build it with
 * {@code ./mvnw verify -Dfullstack4j.docs}; it is written to {@code target/fullstack4j-docs}.
 * </p>
 *
 * @author Daniel Bartl
 */
public final class SystemDocument {

	/** The system property that asks for the document at the end of the test run. */
	public static final String PROPERTY = "fullstack4j.docs";

	/** Where the document is written, relative to the project. */
	public static final Path DIRECTORY = Path.of("target", "fullstack4j-docs");

	/** Where the briefs are, relative to the project. */
	public static final Path BRIEFS = Path.of("docs", "briefs");

	/** The directory of the screenshots, inside {@link #DIRECTORY}. */
	public static final String SCREENS = "screens";

	/** The list of the tour's visits, inside {@link #DIRECTORY}. */
	public static final String SCREENS_LIST = "screens.tsv";

	private static final Pattern VERSION = Pattern.compile("<version>([^<]+)</version>");

	private static final List<String> LAYERS = List.of("boundary", "control", "entity");

	private final Path project;

	private final List<Outcome> outcomes = new ArrayList<>();

	private final Parser parser = Parser.builder().extensions(List.of(TablesExtension.create())).build();

	private final HtmlRenderer renderer = HtmlRenderer.builder()
		.extensions(List.of(TablesExtension.create()))
		.escapeHtml(true)
		.build();

	private Sources sources;

	private Model model;

	private Entities entities;

	private List<ScreenTour.Screen> screens;

	private SystemDocument(Path project) {
		this.project = project;
	}

	/**
	 * Whether the test run was asked to build the document.
	 * @return whether {@code -Dfullstack4j.docs} is set
	 */
	public static boolean isRequested() {
		return System.getProperty(PROPERTY) != null;
	}

	/**
	 * Starts the document of the project in the given directory.
	 * @param project the project's directory, the one holding {@code pom.xml}
	 * @return the document
	 */
	public static SystemDocument of(Path project) {
		return new SystemDocument(project);
	}

	/**
	 * Adds the outcomes of the tests that ran.
	 * @param outcomes how the tests ended
	 * @return this document
	 */
	public SystemDocument outcomes(Collection<Outcome> outcomes) {
		this.outcomes.addAll(outcomes);
		return this;
	}

	/**
	 * Writes the document.
	 * @return its first page, {@code index.html}
	 */
	public Path write() {
		this.sources = Sources.of(this.project);
		this.model = Model.of(this.sources.applicationClass);
		this.entities = Entities.of(this.sources);
		this.screens = readScreens();
		Path directory = this.project.resolve(DIRECTORY);
		try {
			Files.createDirectories(directory);
			Files.writeString(directory.resolve("style.css"), Style.CSS);
			Files.writeString(directory.resolve("index.html"), page("Overview", "index", overview()));
			for (Component component : this.sources.components.values()) {
				Files.writeString(directory.resolve(component.name + ".html"),
						page(title(component), component.name, component(component)));
			}
			Files.writeString(directory.resolve("architecture.html"),
					page("Architecture", "architecture", architecture()));
			Files.writeString(directory.resolve("gaps.html"), page("Gaps", "gaps", gaps()));
		}
		catch (IOException ex) {
			throw new UncheckedIOException(ex);
		}
		return directory.resolve("index.html");
	}

	// ---- the pages

	private String overview() {
		StringBuilder html = new StringBuilder();
		html.append("<h1>").append(escape(this.sources.systemName())).append("</h1>");
		Sources.Markdown brief = this.sources.systemBrief;
		Map<String, String> system = fields(brief.section("System"));
		String mission = system.getOrDefault("mission", this.sources.system.quote());
		if (!mission.isEmpty()) {
			html.append("<p class=\"lead\">").append(inline(sentence(mission))).append("</p>");
		}
		if (system.containsKey("vision")) {
			html.append("<p><strong>Vision:</strong> ").append(inline(sentence(system.get("vision")))).append("</p>");
		}
		html.append(summary());
		html.append("<h2 id=\"capabilities\">Capabilities</h2>");
		html.append(table("Capability", capabilities()));
		List<Component> others = others();
		if (!others.isEmpty()) {
			html.append("<h3>Around the capabilities</h3>").append(table("Component", others));
		}
		html.append(whoDoesWhat(UseCases.of(this.sources, capabilities()), "h2"));
		if (this.model != null) {
			html.append("<h2 id=\"components\">How the components depend on each other</h2>")
				.append("<p>An arrow points from a component to one it uses. Components lower down are used by "
						+ "those above.</p>")
				.append(Diagram.svg(this.model, this.sources, this::status));
		}
		appendSection(html, "Actors", brief.section("Actors"));
		appendSection(html, "Success measures", brief.section("Success measures"));
		String language = !brief.section("Language").isEmpty() ? brief.section("Language")
				: this.sources.system.section("Ubiquitous language");
		appendSection(html, "Glossary", language);
		html.append(screensOf("", "h2"));
		return html.toString();
	}

	private String component(Component component) {
		StringBuilder html = new StringBuilder();
		html.append("<h1>").append(escape(title(component))).append(" ").append(chip(status(component)))
			.append("</h1>");
		html.append("<p class=\"lead\">").append(inline(purpose(component))).append("</p>");

		html.append("<h2 id=\"what\">What it does</h2>");
		html.append(whoDoesWhat(UseCases.of(this.sources, capabilities()).of(component), "h3"));
		html.append(screensOf(component.name, "h3"));
		List<Group> groups = component.requirements();
		if (groups.isEmpty()) {
			html.append(noRequirements(component));
		}
		else {
			html.append("<h3>What it promises</h3>");
			for (Group group : groups) {
				html.append("<section class=\"requirements\"><h4>")
					.append(escape(group.id().isEmpty() ? "" : group.id() + " "))
					.append(inline(group.title()))
					.append("</h4><ul>");
				for (Requirement requirement : group.requirements()) {
					html.append("<li>")
						.append(chip(requirementStatus(component, requirement.id())))
						.append(" <span class=\"id\">")
						.append(requirement.id())
						.append("</span> ")
						.append(inline(requirement.text().toString()))
						.append("</li>");
				}
				html.append("</ul></section>");
			}
		}
		appendSection(html, "Out of scope", component.spec.section("Out of scope"), "h3");

		html.append("<h2 id=\"fits\">How it fits</h2>");
		String interactions = this.sources.systemBrief.section("Interactions")
			.lines()
			.filter((line) -> line.contains("`" + component.name + "`"))
			.collect(Collectors.joining("\n"));
		appendSection(html, "Interactions", interactions, "h3");
		if (this.model != null && this.model.contains(component.name)) {
			html.append("<dl class=\"fits\"><dt>Uses</dt><dd>")
				.append(links(this.model.uses(component.name)))
				.append("</dd><dt>Used by</dt><dd>")
				.append(links(this.model.usedBy(component.name)))
				.append("</dd>");
			// the spec says which events and why; Spring Modulith only sees some of them
			if (component.spec.section("Events").isBlank()) {
				html.append("<dt>Publishes</dt><dd>")
					.append(list(this.model.publishes(component.name)))
					.append("</dd><dt>Listens to</dt><dd>")
					.append(list(this.model.listensTo(component.name)))
					.append("</dd>");
			}
			html.append("</dl>");
		}
		appendSection(html, "Events", component.spec.section("Events"), "h3");
		appendSection(html, "Calls", component.spec.section("Calls"), "h3");
		html.append(entities(component));

		html.append("<h2 id=\"developers\">For developers</h2>");
		appendSection(html, "Operations", component.spec.section("Operations"), "h3");
		if (component.exists()) {
			html.append("<h3>Classes</h3><dl class=\"layers\">");
			for (String layer : LAYERS) {
				List<String> classes = component.classes(layer);
				if (!classes.isEmpty()) {
					html.append("<dt>").append(layer).append("</dt><dd>")
						.append(classes.stream().map((name) -> "<code>" + escape(name) + "</code>")
							.collect(Collectors.joining(", ")))
						.append("</dd>");
				}
			}
			html.append("</dl>");
			html.append("<p>Package <code>")
				.append(escape(this.sources.basePackage + "." + component.name))
				.append("</code></p>");
		}
		if (!component.briefs.isEmpty()) {
			html.append("<h2 id=\"briefs\">Briefs</h2>");
			for (Map.Entry<String, Sources.Markdown> brief : component.briefs.entrySet()) {
				html.append("<details><summary>")
					.append(escape(Objects.requireNonNullElse(brief.getValue().title(), brief.getKey())))
					.append("</summary>")
					.append(markdown(brief.getValue().text()))
					.append("</details>");
			}
		}
		return html.toString();
	}

	// the use case diagram, and the same as a table; nothing without actors, as the briefs name none
	private String whoDoesWhat(UseCases useCases, String level) {
		if (useCases.actors().isEmpty()) {
			return "";
		}
		boolean planned = useCases.areas().stream().flatMap((area) -> area.useCases().stream())
			.anyMatch((useCase) -> !useCase.specified());
		StringBuilder html = new StringBuilder("<" + level + " id=\"use-cases\">Who does what</" + level + ">");
		html.append("<p>A line leads from an actor to what they use")
			.append(useCases.systems().isEmpty() ? "" : ", and on to the external systems it relies on")
			.append(".")
			.append(useCases.areas().stream().flatMap((area) -> area.useCases().stream())
				.allMatch((useCase) -> useCase.actors().isEmpty()) ? ""
						: " Under a use case stand those who do it, where the brief names only some of them.")
			.append(planned ? " What has a dashed outline is in a brief, but not in a spec yet." : "")
			.append("</p><div class=\"wide\" role=\"region\" aria-label=\"Who does what, as a diagram\" tabindex=\"0\">")
			.append(UseCaseDiagram.svg(useCases, this::title, this::status))
			.append("</div><details><summary>The same as a table</summary><div class=\"wide\"><table><thead><tr>"
					+ "<th scope=\"col\">Capability</th><th scope=\"col\">Used by</th>"
					+ "<th scope=\"col\">What it offers</th><th scope=\"col\">Relies on</th></tr></thead><tbody>");
		for (UseCases.Area area : useCases.areas()) {
			html.append("<tr><th scope=\"row\">").append(link(area.component())).append("</th><td>")
				.append(names(area.actors()))
				.append("</td><td>")
				.append(names(area.useCases().stream().map(Object::toString).toList()))
				.append("</td><td>")
				.append(names(area.systems()))
				.append("</td></tr>");
		}
		return html.append("</tbody></table></div></details>").toString();
	}

	// what the spec says about the entities, and the data diagram with the same as a table
	private String entities(Component component) {
		String spec = component.spec.section("Entities");
		List<Entity> entities = this.entities.of(component);
		if (spec.isBlank() && entities.isEmpty()) {
			return "";
		}
		StringBuilder html = new StringBuilder("<h3 id=\"entities\">Entities</h3>").append(markdown(spec));
		if (entities.isEmpty()) {
			return html.toString();
		}
		List<Relation> relations = entities.stream().flatMap((entity) -> entity.relations.stream()).toList();
		boolean counted = relations.stream().anyMatch((relation) -> relation.kind() != Entities.Kind.IS_A);
		boolean parts = entities.stream().anyMatch((entity) -> entity.part);
		boolean foreign = relations.stream().anyMatch((relation) -> !relation.to().component.equals(component.name));
		html.append("<p>Read from the classes.")
			.append(counted ? " A line joins what belongs together: “many” at an end is any number, “1” at most one."
					: "")
			.append(parts ? " A box with round corners is kept as part of the one it is joined to." : "")
			.append(foreign ? " A dashed box is another component's entity." : "")
			.append("</p><div class=\"wide\" role=\"region\" aria-label=\"Entities, as a diagram\" tabindex=\"0\">")
			.append(DataDiagram.svg(entities, (name) -> title(this.sources.components.get(name))))
			.append("</div><details><summary>The same as a table</summary><div class=\"wide\"><table><thead><tr>"
					+ "<th scope=\"col\">Entity</th><th scope=\"col\">What it keeps</th>"
					+ "<th scope=\"col\">Belongs together with</th></tr></thead><tbody>");
		for (Entity entity : entities) {
			html.append("<tr><th scope=\"row\">").append(escape(entity.name)).append("<br><code>")
				.append(escape(entity.className()))
				.append("</code></th><td>")
				.append(names(entity.attributes.stream().map(Object::toString).toList()))
				.append("</td><td>")
				.append(entity.relations.isEmpty() ? "—" : entity.relations.stream()
					.map((relation) -> relation.text(escape(relation.to().name)
							+ (relation.to().component.equals(component.name) ? ""
									: " from " + links(Set.of(relation.to().component)))))
					.collect(Collectors.joining("<br>")))
				.append("</td></tr>");
		}
		return html.append("</tbody></table></div></details>").toString();
	}

	private static String names(Collection<String> names) {
		return names.isEmpty() ? "—" : escape(String.join(", ", names));
	}

	private String noRequirements(Component component) {
		if (!component.exists()) {
			return "<p class=\"note\">Planned: there is no code yet.</p>";
		}
		if (isPlanned(component)) {
			return "<p class=\"note\">Planned: there is only a page saying what will come. "
					+ "<code>/fullstack4j sketch " + component.name + "</code> builds its screens.</p>";
		}
		if (isLayout(component)) {
			return "<p class=\"note\">The layout the other components' pages share: it holds no logic, so it needs "
					+ "no requirements.</p>";
		}
		return "<p class=\"note\">No requirements are specified yet. <code>/fullstack4j new " + component.name
				+ "</code> declares them.</p>";
	}

	private String architecture() {
		StringBuilder html = new StringBuilder("<h1>Architecture</h1>");
		appendSection(html, "Stack", this.sources.system.section("Stack"));
		// the root package's system doc where the code has it, the system brief before
		appendSection(html, "Interactions", either("Components", "Interactions"));
		appendSection(html, "Invariants", either("System invariants", "Invariants"));
		appendSection(html, "Decisions", either("Decisions", "Decisions"));
		if (this.model != null) {
			html.append("<h2>Dependencies</h2><p>A row's component uses the columns' components marked ●.</p>")
				.append(matrix());
		}
		html.append(access());
		html.append(Style.RULES);
		return html.toString();
	}

	private String gaps() {
		StringBuilder html = new StringBuilder("<h1>Gaps</h1>");
		html.append("<p>What the briefs and specs say that the code doesn't do yet, or doesn't prove.</p>");
		List<String> planned = new ArrayList<>();
		List<String> sketched = new ArrayList<>();
		List<String> unproved = new ArrayList<>();
		List<String> unspecified = new ArrayList<>();
		for (Component component : this.sources.components.values()) {
			if (status(component) == Status.NO_SPEC) {
				unspecified.add(link(component));
			}
		}
		for (Component component : capabilities()) {
			Status status = status(component);
			if (status == Status.PLANNED) {
				planned.add(link(component));
			}
			else if (status == Status.SKETCHED) {
				sketched.add(link(component));
			}
			for (Group group : component.requirements()) {
				for (Requirement requirement : group.requirements()) {
					Status requirementStatus = requirementStatus(component, requirement.id());
					if (requirementStatus != Status.PROVED) {
						unproved.add(chip(requirementStatus) + " " + link(component) + " <span class=\"id\">"
								+ requirement.id() + "</span> " + inline(requirement.text().toString()));
					}
				}
			}
		}
		html.append("<h2>Planned capabilities</h2>").append(items(planned, "Every capability has code."));
		html.append("<h2>Sketched, not specified</h2>").append(items(sketched, "Every sketch has a spec."));
		html.append("<h2>Code without a spec</h2>")
			.append(items(unspecified, "Every component states what it promises."));
		html.append("<h2>Requirements not proved</h2>")
			.append(items(unproved, "Every requirement has a passing test."));
		List<String> issues = new ArrayList<>();
		String systemIssues = this.sources.systemBrief.section("Open issues");
		if (!systemIssues.isBlank()) {
			issues.add("<strong>System</strong>" + markdown(systemIssues));
		}
		for (Component component : this.sources.components.values()) {
			for (Map.Entry<String, Sources.Markdown> brief : component.briefs.entrySet()) {
				String open = brief.getValue().section("Open issues");
				if (!open.isBlank() && !open.strip().equalsIgnoreCase("- none")) {
					issues.add("<strong>" + link(component) + "</strong> (" + escape(brief.getKey()) + ")"
							+ markdown(open));
				}
			}
		}
		html.append("<h2>Open issues in the briefs</h2>").append(items(issues, "None."));
		return html.toString();
	}

	// ---- screens

	private String screensOf(String component, String level) {
		List<ScreenTour.Screen> shown = this.screens.stream()
			.filter((screen) -> screen.file() != null && component.equals(componentOf(screen.pageClass())))
			.toList();
		if (shown.isEmpty()) {
			return "";
		}
		StringBuilder html = new StringBuilder("<" + level + ">Screens</" + level + ">");
		Map<String, List<ScreenTour.Screen>> byData = new LinkedHashMap<>();
		shown.forEach((screen) -> byData.computeIfAbsent(screen.data(), (data) -> new ArrayList<>()).add(screen));
		for (Map.Entry<String, List<ScreenTour.Screen>> data : byData.entrySet()) {
			if (byData.size() > 1) {
				html.append("<h4>With ").append(escape(data.getKey())).append(" sample data</h4>");
			}
			html.append("<div class=\"screens\">");
			for (ScreenTour.Screen screen : data.getValue()) {
				String caption = (screen.caption() != null) ? screen.caption()
						: Objects.requireNonNullElse(screen.title(), screen.path());
				html.append("<figure><a href=\"")
					.append(SCREENS)
					.append('/')
					.append(escape(screen.file()))
					.append("\"><img loading=\"lazy\" alt=\"")
					.append(escape(caption + ", as " + screen.persona()))
					.append("\" src=\"")
					.append(SCREENS)
					.append('/')
					.append(escape(screen.file()))
					.append("\"></a><figcaption>")
					.append(escape(caption))
					.append("<span>")
					.append(escape(screen.persona()))
					.append(" · <code>")
					.append(escape(screen.path()))
					.append("</code></span></figcaption></figure>");
			}
			html.append("</div>");
		}
		return html.toString();
	}

	private String access() {
		List<ScreenTour.Screen> visits = this.screens.stream().filter((screen) -> screen.caption() == null).toList();
		if (visits.isEmpty()) {
			return "";
		}
		String data = visits.get(0).data();
		Set<String> personas = new LinkedHashSet<>();
		Map<String, Map<String, String>> rows = new TreeMap<>();
		for (ScreenTour.Screen visit : visits) {
			if (!visit.data().equals(data)) {
				continue;
			}
			personas.add(visit.persona());
			rows.computeIfAbsent(visit.path(), (path) -> new LinkedHashMap<>())
				.put(visit.persona(), visit.outcome());
		}
		StringBuilder html = new StringBuilder("<h2>Who may open what</h2><p>What each persona got when the "
				+ "screenshot tour opened each page, with " + escape(data) + " sample data.</p>");
		html.append("<table class=\"matrix\"><thead><tr><th scope=\"col\">Page</th>");
		personas.forEach((persona) -> html.append("<th scope=\"col\">").append(escape(persona)).append("</th>"));
		html.append("</tr></thead><tbody>");
		for (Map.Entry<String, Map<String, String>> row : rows.entrySet()) {
			html.append("<tr><th scope=\"row\"><code>").append(escape(row.getKey())).append("</code></th>");
			for (String persona : personas) {
				String outcome = row.getValue().getOrDefault(persona, "");
				String shown = outcome.equals("200") ? "✓" : outcome;
				html.append("<td class=\"")
					.append(outcome.equals("200") ? "yes" : "no")
					.append("\">")
					.append(escape(shown))
					.append("</td>");
			}
			html.append("</tr>");
		}
		return html.append("</tbody></table>").toString();
	}

	private String matrix() {
		List<String> names = this.model.names();
		StringBuilder html = new StringBuilder("<table class=\"matrix dsm\"><thead><tr><th></th>");
		names.forEach((name) -> html.append("<th scope=\"col\"><span>").append(escape(name)).append("</span></th>"));
		html.append("</tr></thead><tbody>");
		for (String row : names) {
			html.append("<tr><th scope=\"row\">").append(escape(row)).append("</th>");
			Set<String> uses = this.model.uses(row);
			for (String column : names) {
				html.append(row.equals(column) ? "<td class=\"self\"></td>"
						: uses.contains(column) ? "<td class=\"yes\">●</td>" : "<td></td>");
			}
			html.append("</tr>");
		}
		return html.append("</tbody></table>").toString();
	}

	private List<ScreenTour.Screen> readScreens() {
		Path list = this.project.resolve(DIRECTORY).resolve(SCREENS_LIST);
		if (!Files.isRegularFile(list)) {
			return List.of();
		}
		return Sources.text(list).lines().filter((line) -> !line.isBlank()).map(ScreenTour.Screen::parse).toList();
	}

	private String componentOf(String className) {
		if (className == null) {
			return "";
		}
		String base = this.sources.basePackage + ".";
		if (!className.startsWith(base)) {
			return "";
		}
		String rest = className.substring(base.length());
		return rest.contains(".") ? rest.substring(0, rest.indexOf('.')) : "";
	}

	private String table(String kind, List<Component> components) {
		StringBuilder html = new StringBuilder("<div class=\"wide\"><table class=\"capabilities\"><thead><tr><th scope=\"col\">")
			.append(kind)
			.append("</th><th scope=\"col\">What it does</th><th scope=\"col\">Status</th>"
					+ "<th scope=\"col\">Requirements</th></tr></thead><tbody>");
		for (Component component : components) {
			Progress progress = progress(component);
			html.append("<tr><th scope=\"row\">")
				.append(link(component))
				.append("</th><td>")
				.append(inline(purpose(component)))
				.append("</td><td>")
				.append(chip(status(component)))
				.append("</td><td>")
				.append(progress.total() == 0 ? "—" : progress.proved() + " of " + progress.total() + " proved")
				.append("</td></tr>");
		}
		return html.append("</tbody></table></div>").toString();
	}

	// ---- statuses

	enum Status {

		PLANNED("planned"), SKETCHED("sketched"), NO_SPEC("no spec"), LAYOUT("layout"), SPECIFIED("specified"), BUILT("built"),
		DECLARED("not tested"),
		PROVED("proved"), FAILING("failing");

		final String label;

		Status(String label) {
			this.label = label;
		}

	}

	record Progress(int proved, int total) {
	}

	private Status status(Component component) {
		if (!component.exists()) {
			return Status.PLANNED;
		}
		Progress progress = progress(component);
		if (progress.total() == 0) {
			// the app map marks a component that has only a page saying what it will show
			if (isPlanned(component)) {
				return Status.PLANNED;
			}
			// the shared layout only composes pages, so it promises nothing a test could prove
			if (isLayout(component)) {
				return Status.LAYOUT;
			}
			// the sketch mode marks a sketch's spec; other code without requirements has no spec
			return isSketch(component) ? Status.SKETCHED : Status.NO_SPEC;
		}
		return (progress.proved() == progress.total()) ? Status.BUILT : Status.SPECIFIED;
	}

	private static boolean isSketch(Component component) {
		return component.spec.quote().toLowerCase(Locale.ROOT).startsWith("sketch");
	}

	private static boolean isPlanned(Component component) {
		return component.spec.quote().toLowerCase(Locale.ROOT).startsWith("planned");
	}

	// a component around the capabilities that holds only a boundary, exposed as the layout
	private boolean isLayout(Component component) {
		return component.exposesLayout() && component.classes("control").isEmpty()
				&& component.classes("entity").isEmpty()
				&& this.sources.capabilities().stream()
					.noneMatch((capability) -> capability.name().equals(component.name));
	}

	private Progress progress(Component component) {
		int proved = 0;
		int total = 0;
		for (Group group : component.requirements()) {
			for (Requirement requirement : group.requirements()) {
				total++;
				if (requirementStatus(component, requirement.id()) == Status.PROVED) {
					proved++;
				}
			}
		}
		return new Progress(proved, total);
	}

	private Status requirementStatus(Component component, String id) {
		String testPackage = this.sources.basePackage + "." + component.name;
		List<Outcome> tests = this.outcomes.stream()
			.filter((outcome) -> outcome.isIn(testPackage) && id.equals(outcome.requirement()))
			.toList();
		if (tests.isEmpty()) {
			return Status.DECLARED;
		}
		return tests.stream().anyMatch((test) -> test.status() == Outcome.Status.FAILED) ? Status.FAILING
				: tests.stream().anyMatch((test) -> test.status() == Outcome.Status.PASSED) ? Status.PROVED
						: Status.DECLARED;
	}

	// the system brief's capabilities, or without one, the components with requirements
	private List<Component> capabilities() {
		Set<String> named = this.sources.capabilities().stream().map(Sources.Capability::name)
			.collect(Collectors.toCollection(LinkedHashSet::new));
		List<Component> capabilities = new ArrayList<>();
		for (Component component : this.sources.components.values()) {
			if (named.isEmpty() ? !component.requirements().isEmpty() : named.contains(component.name)) {
				capabilities.add(component);
			}
		}
		return capabilities;
	}

	private List<Component> others() {
		List<Component> capabilities = capabilities();
		return this.sources.components.values().stream().filter((component) -> !capabilities.contains(component))
			.toList();
	}

	private String title(Component component) {
		if (component.spec.title() != null) {
			return component.spec.title();
		}
		return component.name.substring(0, 1).toUpperCase(Locale.ROOT) + component.name.substring(1);
	}

	private String purpose(Component component) {
		String quote = component.spec.quote();
		if (!quote.isEmpty() && !isSketch(component) && !isPlanned(component)) {
			return quote;
		}
		if (quote.isEmpty()) {
			// a classic Javadoc: its first paragraph
			String first = component.spec.text().strip().split("\\n\\s*\\n")[0];
			if (!first.isBlank() && !first.startsWith("#")) {
				return first.replace('\n', ' ');
			}
		}
		return this.sources.capabilities().stream()
			.filter((capability) -> capability.name().equals(component.name))
			.map(Sources.Capability::text)
			.map(SystemDocument::sentence)
			.findFirst()
			.orElse(quote);
	}

	// ---- html

	private String page(String title, String current, String body) {
		StringBuilder nav = new StringBuilder("<nav class=\"site\" aria-label=\"Document\"><a class=\"brand\" href=\"index.html\">")
			.append(escape(this.sources.systemName()))
			.append("</a><ul>");
		nav.append(navItem("index", "Overview", current));
		for (Component component : capabilities()) {
			nav.append(navItem(component.name, title(component), current));
		}
		nav.append(navItem("architecture", "Architecture", current));
		nav.append(navItem("gaps", "Gaps", current));
		nav.append("</ul></nav>");
		return """
				<!DOCTYPE html>
				<html lang="en">
				<head>
				<meta charset="utf-8">
				<meta name="viewport" content="width=device-width, initial-scale=1">
				<title>%s · %s</title>
				<link rel="stylesheet" href="style.css">
				</head>
				<body>
				%s
				<main>
				%s
				</main>
				<footer>%s</footer>
				</body>
				</html>
				""".formatted(escape(title), escape(this.sources.systemName()), nav, body, stamp());
	}

	private static String navItem(String page, String label, String current) {
		return "<li><a href=\"" + page + ".html\"" + (page.equals(current) ? " aria-current=\"page\"" : "") + ">"
				+ escape(label) + "</a></li>";
	}

	private String stamp() {
		String version = "";
		Path pom = this.project.resolve("pom.xml");
		if (Files.isRegularFile(pom)) {
			String text = Sources.text(pom).replaceAll("(?s)<parent>.*?</parent>", "");
			Matcher matcher = VERSION.matcher(text);
			if (matcher.find()) {
				version = "Version " + escape(matcher.group(1)) + " · ";
			}
		}
		String commit = commit();
		return version + "Built " + LocalDate.now() + (commit.isEmpty() ? "" : " · Commit <code>" + commit + "</code>")
				+ " · from the briefs, the specs and the tests, by fullstack4j";
	}

	private String commit() {
		Path git = this.project.resolve(".git");
		try {
			for (Path dir = this.project.toAbsolutePath(); dir != null && !Files.exists(git); dir = dir.getParent()) {
				git = dir.resolve(".git");
			}
			if (!Files.isDirectory(git)) {
				return "";
			}
			String head = Files.readString(git.resolve("HEAD")).strip();
			if (head.startsWith("ref: ")) {
				Path ref = git.resolve(head.substring(5));
				if (Files.isRegularFile(ref)) {
					return Files.readString(ref).strip().substring(0, 7);
				}
				Path packed = git.resolve("packed-refs");
				if (Files.isRegularFile(packed)) {
					String name = head.substring(5);
					return Files.readAllLines(packed).stream().filter((line) -> line.endsWith(" " + name))
						.map((line) -> line.substring(0, 7)).findFirst().orElse("");
				}
				return "";
			}
			return head.substring(0, Math.min(7, head.length()));
		}
		catch (IOException ex) {
			return "";
		}
	}

	private String either(String systemDoc, String systemBrief) {
		String section = this.sources.system.section(systemDoc);
		return section.isBlank() ? this.sources.systemBrief.section(systemBrief) : section;
	}

	private void appendSection(StringBuilder html, String heading, String markdown) {
		appendSection(html, heading, markdown, "h2");
	}

	private void appendSection(StringBuilder html, String heading, String markdown, String level) {
		if (markdown != null && !markdown.isBlank()) {
			html.append('<').append(level).append('>').append(escape(heading)).append("</").append(level)
				.append('>').append(markdown(markdown));
		}
	}

	private String markdown(String markdown) {
		return this.renderer.render(this.parser.parse(markdown));
	}

	private String inline(String markdown) {
		String html = markdown(markdown).strip();
		if (html.startsWith("<p>") && html.endsWith("</p>") && html.indexOf("<p>", 1) < 0) {
			return html.substring(3, html.length() - 4);
		}
		return html;
	}

	// the "- key: value" lines of a section
	private static Map<String, String> fields(String markdown) {
		Map<String, String> fields = new LinkedHashMap<>();
		markdown.lines().map(FIELD::matcher).filter(Matcher::matches)
			.forEach((field) -> fields.putIfAbsent(field.group(1).toLowerCase(Locale.ROOT), field.group(2).strip()));
		return fields;
	}

	private static final Pattern FIELD = Pattern.compile("^\\s*[-*]\\s+([A-Za-z ]+):\\s+(.+)$");

	// a brief's one-liner as a sentence: capitalized, with a full stop
	static String sentence(String text) {
		String strip = text.strip();
		if (strip.isEmpty()) {
			return strip;
		}
		String capitalized = Character.toUpperCase(strip.charAt(0)) + strip.substring(1);
		return capitalized.matches("(?s).*[.!?)]$") ? capitalized : capitalized + ".";
	}

	private String summary() {
		Map<Status, Integer> counts = new LinkedHashMap<>();
		for (Component component : capabilities()) {
			counts.merge(status(component), 1, Integer::sum);
		}
		if (counts.isEmpty()) {
			return "";
		}
		return "<p class=\"summary\">" + counts.entrySet().stream()
			.sorted(Map.Entry.comparingByKey())
			.map((entry) -> chip(entry.getKey()) + " " + entry.getValue())
			.collect(Collectors.joining(" ")) + "</p>";
	}

	static String chip(Status status) {
		return "<span class=\"chip " + status.name().toLowerCase(Locale.ROOT) + "\">" + status.label + "</span>";
	}

	private String link(Component component) {
		return "<a href=\"" + component.name + ".html\">" + escape(title(component)) + "</a>";
	}

	private String links(Set<String> names) {
		if (names.isEmpty()) {
			return "—";
		}
		return names.stream().map((name) -> this.sources.components.containsKey(name)
				? link(this.sources.components.get(name)) : escape(name)).collect(Collectors.joining(", "));
	}

	private static String list(Collection<String> names) {
		return names.isEmpty() ? "—" : names.stream().map((name) -> "<code>" + escape(name) + "</code>")
			.collect(Collectors.joining(", "));
	}

	private static String items(List<String> items, String none) {
		if (items.isEmpty()) {
			return "<p class=\"note\">" + escape(none) + "</p>";
		}
		return "<ul class=\"gaps\">" + items.stream().map((item) -> "<li>" + item + "</li>").collect(Collectors.joining())
				+ "</ul>";
	}

	static String escape(String text) {
		return (text == null) ? "" : text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
			.replace("\"", "&quot;");
	}

	/**
	 * Spring Modulith's view of the application: which components use which, and their events.
	 */
	static final class Model {

		private final Map<String, Set<String>> uses = new TreeMap<>();

		private final Map<String, List<String>> publishes = new TreeMap<>();

		private final Map<String, List<String>> listensTo = new TreeMap<>();

		static Model of(String applicationClass) {
			try {
				Class<?> type = Class.forName(applicationClass, false, Thread.currentThread().getContextClassLoader());
				org.springframework.modulith.core.ApplicationModules modules = org.springframework.modulith.core.ApplicationModules
					.of(type);
				Model model = new Model();
				modules.forEach((module) -> {
					String name = module.getIdentifier().toString();
					model.uses.put(name, module.getDirectDependencies(modules)
						.uniqueModules()
						.map((used) -> used.getIdentifier().toString())
						.filter((used) -> !used.equals(name))
						.collect(Collectors.toCollection(TreeSet::new)));
					model.publishes.put(name, module.getPublishedEvents().stream()
						.map((event) -> event.getType().getSimpleName()).distinct().sorted().toList());
					model.listensTo.put(name, module.getEventsListenedTo(modules).stream()
						.map((event) -> event.getSimpleName()).distinct().sorted().toList());
				});
				return model;
			}
			catch (Exception | LinkageError ex) {
				return null;
			}
		}

		boolean contains(String name) {
			return this.uses.containsKey(name);
		}

		List<String> names() {
			return List.copyOf(this.uses.keySet());
		}

		Set<String> uses(String name) {
			return this.uses.getOrDefault(name, Set.of());
		}

		Set<String> usedBy(String name) {
			return this.uses.entrySet().stream().filter((entry) -> entry.getValue().contains(name))
				.map(Map.Entry::getKey).collect(Collectors.toCollection(TreeSet::new));
		}

		List<String> publishes(String name) {
			return this.publishes.getOrDefault(name, List.of());
		}

		List<String> listensTo(String name) {
			return this.listensTo.getOrDefault(name, List.of());
		}

	}

}
