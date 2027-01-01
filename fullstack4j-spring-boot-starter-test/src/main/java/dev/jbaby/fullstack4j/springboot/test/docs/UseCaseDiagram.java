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
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;

import dev.jbaby.fullstack4j.springboot.test.docs.Sources.Component;
import dev.jbaby.fullstack4j.springboot.test.docs.SystemDocument.Status;
import dev.jbaby.fullstack4j.springboot.test.docs.UseCases.Area;
import dev.jbaby.fullstack4j.springboot.test.docs.UseCases.UseCase;

/**
 * The use cases as SVG: the actors on the left, a box per capability holding its use cases in the
 * middle, and the external systems on the right.
 *
 * @author Daniel Bartl
 */
final class UseCaseDiagram {

	private static final int MARGIN = 12;

	/** The width of an actor, and of an external system. */
	private static final int SIDE = 150;

	/** The room for the lines between the columns. */
	private static final int GAP = 90;

	private static final int CASE_WIDTH = 212;

	private static final int CASE_HEIGHT = 38;

	private static final int PADDING = 14;

	private static final int TITLE = 34;

	private static final int AREA_WIDTH = 2 * CASE_WIDTH + 3 * PADDING;

	private static final int AREA_GAP = 18;

	private static final int FIGURE = 46;

	private static final int LINE = 17;

	/** How many characters fit on a line, as the text is measured nowhere. */
	private static final int SIDE_CHARACTERS = 18;

	private static final int CASE_CHARACTERS = 28;

	/** And of the smaller text that says who does it. */
	private static final int ACTOR_CHARACTERS = 33;

	private UseCaseDiagram() {
	}

	static String svg(UseCases useCases, Function<Component, String> title, Function<Component, Status> status) {
		List<Area> areas = useCases.areas();
		int areasHeight = areas.stream().mapToInt(UseCaseDiagram::height).sum() + (areas.size() - 1) * AREA_GAP;
		List<String> actors = useCases.actors();
		List<String> systems = useCases.systems();
		int height = Math.max(areasHeight, Math.max(stacked(actors, FIGURE), stacked(systems, PADDING * 2)));
		int left = MARGIN + SIDE + GAP;
		int right = left + AREA_WIDTH + GAP;
		int width = (systems.isEmpty() ? left + AREA_WIDTH : right + SIDE) + MARGIN;

		Map<Area, Integer> tops = new HashMap<>();
		int y = MARGIN + (height - areasHeight) / 2;
		for (Area area : areas) {
			tops.put(area, y);
			y += height(area) + AREA_GAP;
		}
		Map<String, Integer> actorTops = place(actors, FIGURE, areas, Area::actors, tops, height);
		Map<String, Integer> systemTops = place(systems, PADDING * 2, areas, Area::systems, tops, height);

		StringBuilder svg = new StringBuilder();
		svg.append("<svg class=\"diagram use-cases\" role=\"group\" aria-label=\"Who does what\" viewBox=\"0 0 ")
			.append(width).append(' ').append(height + 2 * MARGIN)
			.append("\" width=\"").append(width).append("\">");
		for (Area area : areas) {
			int middle = tops.get(area) + height(area) / 2;
			String name = title.apply(area.component());
			for (String actor : area.actors()) {
				edge(svg, actor + " uses " + name, MARGIN + SIDE / 2 + 18, actorTops.get(actor) + 19, left, middle);
			}
			for (String system : area.systems()) {
				edge(svg, name + " relies on " + system, left + AREA_WIDTH, middle, right,
						systemTops.get(system) + block(system, PADDING * 2) / 2);
			}
		}
		actorTops.forEach((actor, top) -> actor(svg, actor, top));
		for (Area area : areas) {
			area(svg, area, left, tops.get(area), title.apply(area.component()), status.apply(area.component()));
		}
		systemTops.forEach((system, top) -> system(svg, system, right, top));
		return svg.append("</svg>").toString();
	}

	private static void edge(StringBuilder svg, String title, int x1, int y1, int x2, int y2) {
		int middle = (x1 + x2) / 2;
		svg.append("<path class=\"edge\" d=\"M ").append(x1).append(' ').append(y1)
			.append(" C ").append(middle).append(' ').append(y1)
			.append(", ").append(middle).append(' ').append(y2)
			.append(", ").append(x2).append(' ').append(y2)
			.append("\"><title>").append(SystemDocument.escape(title)).append("</title></path>");
	}

	private static void actor(StringBuilder svg, String name, int top) {
		int x = MARGIN + SIDE / 2;
		svg.append("<circle class=\"figure\" cx=\"").append(x).append("\" cy=\"").append(top + 8)
			.append("\" r=\"6\"/><path class=\"figure\" d=\"M ").append(x).append(' ').append(top + 14)
			.append(" v 13 M ").append(x - 10).append(' ').append(top + 19).append(" h 20 M ")
			.append(x - 8).append(' ').append(top + 38).append(" l 8 -11 l 8 11\"/>");
		text(svg, "", wrap(name, SIDE_CHARACTERS), x, top + FIGURE + LINE - 4);
	}

	private static void system(StringBuilder svg, String name, int x, int top) {
		List<String> lines = wrap(name, SIDE_CHARACTERS);
		svg.append("<rect class=\"node other\" x=\"").append(x).append("\" y=\"").append(top)
			.append("\" width=\"").append(SIDE).append("\" height=\"").append(block(name, PADDING * 2))
			.append("\" rx=\"2\"/>");
		text(svg, "", lines, x + SIDE / 2, top + PADDING + LINE - 4);
	}

	private static void area(StringBuilder svg, Area area, int x, int top, String title, Status status) {
		svg.append("<rect class=\"node ").append(status.name().toLowerCase(Locale.ROOT)).append("\" x=\"").append(x)
			.append("\" y=\"").append(top).append("\" width=\"").append(AREA_WIDTH).append("\" height=\"")
			.append(height(area)).append("\" rx=\"8\"/><a href=\"")
			.append(SystemDocument.escape(area.component().name)).append(".html\">");
		text(svg, "", List.of(title), x + AREA_WIDTH / 2, top + 23);
		svg.append("</a>");
		int height = caseHeight(area);
		for (int i = 0; i < area.useCases().size(); i++) {
			UseCase useCase = area.useCases().get(i);
			int caseX = x + PADDING + (i % 2) * (CASE_WIDTH + PADDING);
			int caseY = top + TITLE + (i / 2) * (height + PADDING / 2);
			svg.append("<rect class=\"case").append(useCase.specified() ? "" : " planned").append("\" x=\"")
				.append(caseX).append("\" y=\"").append(caseY).append("\" width=\"").append(CASE_WIDTH)
				.append("\" height=\"").append(height).append("\" rx=\"").append(CASE_HEIGHT / 2).append("\"/>");
			List<String> lines = wrap(useCase.name(), CASE_CHARACTERS);
			int baseline = caseY + height / 2 + 5 - (lines(useCase) - 1) * LINE / 2;
			text(svg, "small", lines, caseX + CASE_WIDTH / 2, baseline);
			if (!useCase.actors().isEmpty()) {
				text(svg, "by", by(useCase), caseX + CASE_WIDTH / 2, baseline + lines.size() * LINE);
			}
		}
	}

	private static void text(StringBuilder svg, String style, List<String> lines, int x, int baseline) {
		svg.append("<text").append(style.isEmpty() ? "" : " class=\"" + style + "\"").append('>');
		for (int i = 0; i < lines.size(); i++) {
			svg.append("<tspan x=\"").append(x).append("\" y=\"").append(baseline + i * LINE).append("\">")
				.append(SystemDocument.escape(lines.get(i))).append((i < lines.size() - 1) ? " " : "")
				.append("</tspan>");
		}
		svg.append("</text>");
	}

	private static List<String> by(UseCase useCase) {
		return wrap(String.join(", ", useCase.actors()), ACTOR_CHARACTERS);
	}

	private static int lines(UseCase useCase) {
		return wrap(useCase.name(), CASE_CHARACTERS).size() + (useCase.actors().isEmpty() ? 0 : by(useCase).size());
	}

	/** The same for all of an area, so that its rows stay even. */
	private static int caseHeight(Area area) {
		return Math.max(CASE_HEIGHT,
				area.useCases().stream().mapToInt((useCase) -> lines(useCase) * LINE + 8).max().orElse(0));
	}

	private static int height(Area area) {
		int rows = (area.useCases().size() + 1) / 2;
		return (rows == 0) ? TITLE + 4 : TITLE + rows * caseHeight(area) + (rows - 1) * PADDING / 2 + PADDING;
	}

	private static int block(String name, int above) {
		return above + wrap(name, SIDE_CHARACTERS).size() * LINE;
	}

	private static int stacked(List<String> names, int above) {
		return names.stream().mapToInt((name) -> block(name, above) + AREA_GAP).sum();
	}

	/** Each name next to the middle of its capabilities, moved as far as the names above and below need. */
	private static Map<String, Integer> place(List<String> names, int above, List<Area> areas,
			Function<Area, Set<String>> namesOf, Map<Area, Integer> tops, int height) {
		Map<String, Double> wanted = new HashMap<>();
		for (String name : names) {
			double middle = areas.stream().filter((area) -> namesOf.apply(area).contains(name))
				.mapToInt((area) -> tops.get(area) + height(area) / 2).average().orElse(0);
			wanted.put(name, middle - block(name, above) / 2.0);
		}
		List<String> sorted = new ArrayList<>(names);
		sorted.sort(Comparator.comparingDouble(wanted::get));
		Map<String, Integer> placed = new LinkedHashMap<>();
		int next = MARGIN;
		int after = sorted.stream().mapToInt((name) -> block(name, above) + AREA_GAP).sum() - AREA_GAP;
		for (String name : sorted) {
			int latest = MARGIN + height - after;
			int top = Math.max(next, Math.min(latest, (int) Math.round(wanted.get(name))));
			placed.put(name, top);
			next = top + block(name, above) + AREA_GAP;
			after -= block(name, above) + AREA_GAP;
		}
		return placed;
	}

	static List<String> wrap(String text, int characters) {
		List<String> lines = new ArrayList<>();
		StringBuilder line = new StringBuilder();
		for (String word : text.split("\\s+")) {
			if (!line.isEmpty() && line.length() + 1 + word.length() > characters) {
				lines.add(line.toString());
				line.setLength(0);
			}
			line.append(line.isEmpty() ? "" : " ").append(word);
		}
		lines.add(line.toString());
		return lines;
	}

}
