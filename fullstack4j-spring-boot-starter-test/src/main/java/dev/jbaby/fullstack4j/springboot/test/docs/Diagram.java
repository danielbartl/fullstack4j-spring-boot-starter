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
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Function;

import dev.jbaby.fullstack4j.springboot.test.docs.SystemDocument.Model;
import dev.jbaby.fullstack4j.springboot.test.docs.SystemDocument.Status;

/**
 * The components as boxes in layers, as SVG: a component sits above every component it uses, so
 * the arrows point down. Spring Modulith keeps the components free of cycles, which makes the
 * layers exist.
 *
 * @author Daniel Bartl
 */
final class Diagram {

	private static final int WIDTH = 150;

	private static final int HEIGHT = 44;

	private static final int GAP_X = 28;

	private static final int GAP_Y = 64;

	private static final int MARGIN = 12;

	private Diagram() {
	}

	static String svg(Model model, Sources sources, Function<Sources.Component, Status> status) {
		Map<String, Integer> depth = new HashMap<>();
		for (String name : model.names()) {
			depth(name, model, depth, new ArrayList<>());
		}
		int top = depth.values().stream().mapToInt(Integer::intValue).max().orElse(0);
		Map<Integer, List<String>> rows = new TreeMap<>();
		for (String name : model.names()) {
			rows.computeIfAbsent(top - depth.get(name), (row) -> new ArrayList<>()).add(name);
		}
		// the components the briefs plan, without code yet, in a row of their own
		List<String> planned = sources.components.values().stream()
			.filter((component) -> !model.contains(component.name) && !component.exists())
			.map((component) -> component.name)
			.toList();
		if (!planned.isEmpty()) {
			rows.put(rows.size(), new ArrayList<>(planned));
		}
		List<String> drawn = rows.values().stream().flatMap(List::stream).toList();
		if (drawn.isEmpty()) {
			return "";
		}
		int columns = rows.values().stream().mapToInt(List::size).max().orElse(1);
		int width = MARGIN * 2 + columns * WIDTH + (columns - 1) * GAP_X;
		int height = MARGIN * 2 + rows.size() * HEIGHT + (rows.size() - 1) * GAP_Y;
		Map<String, int[]> at = new HashMap<>();
		for (Map.Entry<Integer, List<String>> row : rows.entrySet()) {
			List<String> names = row.getValue();
			int rowWidth = names.size() * WIDTH + (names.size() - 1) * GAP_X;
			int x = (width - rowWidth) / 2;
			int y = MARGIN + row.getKey() * (HEIGHT + GAP_Y);
			for (String name : names) {
				at.put(name, new int[] { x, y });
				x += WIDTH + GAP_X;
			}
		}
		StringBuilder svg = new StringBuilder();
		svg.append("<svg class=\"diagram\" role=\"img\" aria-label=\"How the components depend on each other\" ")
			.append("viewBox=\"0 0 ")
			.append(width)
			.append(' ')
			.append(height)
			.append("\" width=\"")
			.append(width)
			.append("\"><defs><marker id=\"arrow\" viewBox=\"0 0 10 10\" refX=\"9\" refY=\"5\" markerWidth=\"7\" ")
			.append("markerHeight=\"7\" orient=\"auto-start-reverse\"><path d=\"M 0 0 L 10 5 L 0 10 z\"/></marker></defs>");
		for (String from : model.names()) {
			int[] source = at.get(from);
			for (String to : model.uses(from)) {
				int[] target = at.get(to);
				if (target == null) {
					continue;
				}
				int x1 = source[0] + WIDTH / 2;
				int y1 = source[1] + HEIGHT;
				int x2 = target[0] + WIDTH / 2;
				int y2 = target[1];
				int middle = (y1 + y2) / 2;
				svg.append("<path class=\"edge\" marker-end=\"url(#arrow)\" d=\"M ")
					.append(x1).append(' ').append(y1)
					.append(" C ").append(x1).append(' ').append(middle)
					.append(", ").append(x2).append(' ').append(middle)
					.append(", ").append(x2).append(' ').append(y2)
					.append("\"/>");
			}
		}
		for (String name : drawn) {
			int[] position = at.get(name);
			Sources.Component component = sources.components.get(name);
			String kind = (component == null) ? "other" : status.apply(component).name().toLowerCase(Locale.ROOT);
			String label = SystemDocument.escape(name);
			String box = "<rect class=\"node " + kind + "\" x=\"" + position[0] + "\" y=\"" + position[1]
					+ "\" width=\"" + WIDTH + "\" height=\"" + HEIGHT + "\" rx=\"8\"/>" + "<text x=\""
					+ (position[0] + WIDTH / 2) + "\" y=\"" + (position[1] + HEIGHT / 2 + 5) + "\">" + label
					+ "</text>";
			if (component != null) {
				svg.append("<a href=\"").append(label).append(".html\">").append(box).append("</a>");
			}
			else {
				svg.append(box);
			}
		}
		return svg.append("</svg>").toString();
	}

	// the longest chain of components below this one
	private static int depth(String name, Model model, Map<String, Integer> depth, List<String> path) {
		Integer known = depth.get(name);
		if (known != null) {
			return known;
		}
		if (path.contains(name)) {
			return 0;
		}
		path.add(name);
		int deepest = -1;
		for (String used : model.uses(name)) {
			if (model.contains(used)) {
				deepest = Math.max(deepest, depth(used, model, depth, path));
			}
		}
		path.remove(name);
		depth.put(name, deepest + 1);
		return deepest + 1;
	}

}
