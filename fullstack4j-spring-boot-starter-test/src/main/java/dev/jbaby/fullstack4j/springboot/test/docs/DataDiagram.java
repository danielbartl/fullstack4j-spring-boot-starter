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
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;

import dev.jbaby.fullstack4j.springboot.test.docs.Entities.Attribute;
import dev.jbaby.fullstack4j.springboot.test.docs.Entities.Entity;
import dev.jbaby.fullstack4j.springboot.test.docs.Entities.Kind;
import dev.jbaby.fullstack4j.springboot.test.docs.Entities.Relation;

/**
 * A component's entities as SVG: a box each, with its fields, in rows. What there is one of stands
 * above what there are many of, and a line joins the two, with how many at each end. Another
 * component's entity has a box with only its name.
 *
 * @author Daniel Bartl
 */
final class DataDiagram {

	private static final int MARGIN = 12;

	private static final int GAP_X = 36;

	/** The room for a box's lines above and below it, where "1" and "many" stand. */
	private static final int GAP_Y = 36;

	/** How far a line runs straight from a box, past "1" or "many" next to it. */
	private static final int STRAIGHT = 22;

	private static final int TITLE = 34;

	private static final int LINE = 20;

	private static final int PADDING = 12;

	private static final int NARROWEST = 130;

	/** The room between two lines on the same box, wide enough for "many". */
	private static final int PORT = 46;

	/** How wide entities that relate to nothing may stand next to each other. */
	private static final int ROW = 1000;

	/** The most fields a box shows; the table has them all. */
	private static final int MOST_FIELDS = 12;

	/** How wide a character is, rather too wide than too narrow, as the text is measured nowhere. */
	private static final double CHARACTER = 7.4;

	private final Map<Entity, Node> nodes = new LinkedHashMap<>();

	private final List<Edge> edges = new ArrayList<>();

	private final List<List<Node>> rows = new ArrayList<>();

	private final List<Integer> tops = new ArrayList<>();

	private final StringBuilder svg = new StringBuilder();

	private final Function<String, String> title;

	private DataDiagram(Function<String, String> title) {
		this.title = title;
	}

	/**
	 * Draws the entities.
	 * @param entities the component's entities and their parts
	 * @param title the title of a component, by its name
	 */
	static String svg(List<Entity> entities, Function<String, String> title) {
		DataDiagram diagram = new DataDiagram(title);
		String component = entities.get(0).component;
		entities.forEach((entity) -> diagram.node(entity, component));
		for (Entity entity : entities) {
			entity.relations.stream().filter((relation) -> !relation.isInverse()).forEach((relation) -> {
				Node from = diagram.nodes.get(entity);
				Node to = diagram.node(relation.to(), component);
				if (from == to) {
					from.loops.add(relation);
				}
				else {
					// the one above the many, the other entity above who keeps its id
					boolean below = relation.kind() != Kind.HOLDS || relation.fromMany() && !relation.toMany();
					diagram.edges.add(below ? new Edge(relation, to, from) : new Edge(relation, from, to));
				}
			});
		}
		diagram.measure();
		diagram.layer();
		diagram.arrange();
		return diagram.draw(title.apply(component));
	}

	private Node node(Entity entity, String component) {
		return this.nodes.computeIfAbsent(entity, (key) -> new Node(key, !key.component.equals(component)));
	}

	// ---- how large

	private void measure() {
		for (Node node : this.nodes.values()) {
			double width = Math.max(NARROWEST, node.entity.name.length() * 8.6 + 2 * PADDING);
			if (node.foreign) {
				width = Math.max(width, subtitle(node).length() * CHARACTER + 2 * PADDING);
				node.height = TITLE + LINE;
			}
			else {
				for (Attribute attribute : node.shown()) {
					width = Math.max(width,
							(attribute.name().length() + attribute.kind().length() + 3) * CHARACTER + 2 * PADDING);
				}
				int lines = node.shown().size() + (node.hidden() > 0 ? 1 : 0);
				node.height = (lines == 0) ? TITLE + 4 : TITLE + lines * LINE + PADDING;
			}
			node.height = Math.max(node.height, TITLE + node.loops.size() * 2 * LINE);
			int above = (int) this.edges.stream().filter((edge) -> edge.bottom == node).count();
			int below = (int) this.edges.stream().filter((edge) -> edge.top == node).count();
			node.box = (int) Math.max(width, Math.max(above, below) * PORT);
			node.width = node.box + node.loops.stream()
				.mapToInt((loop) -> (int) (loopText(loop).length() * CHARACTER) + 40).max().orElse(0);
		}
	}

	private String subtitle(Node node) {
		return "in " + this.title.apply(node.entity.component);
	}

	private static String loopText(Relation loop) {
		return loop.label() + ": " + (loop.toMany() ? "many" : "1");
	}

	// ---- which row

	private void layer() {
		breakCircles();
		Set<Node> joined = new HashSet<>();
		this.edges.forEach((edge) -> joined.addAll(List.of(edge.top, edge.bottom)));
		// each below everything above it
		for (boolean moved = true; moved;) {
			moved = false;
			for (Edge edge : this.edges) {
				if (edge.bottom.row <= edge.top.row) {
					edge.bottom.row = edge.top.row + 1;
					moved = true;
				}
			}
		}
		// and what has nothing above it right above the first below it, for short lines
		for (Node node : joined) {
			if (this.edges.stream().noneMatch((edge) -> edge.bottom == node)) {
				node.row = this.edges.stream().filter((edge) -> edge.top == node).mapToInt((edge) -> edge.bottom.row)
					.min().orElse(1) - 1;
			}
		}
		for (Node node : this.nodes.values()) {
			if (joined.contains(node)) {
				row(node.row).add(node);
			}
		}
		// a line over several rows goes through each of them, so that no box covers it
		for (Edge edge : this.edges) {
			edge.path.add(edge.top);
			for (int row = edge.top.row + 1; row < edge.bottom.row; row++) {
				Node bend = new Node(null, false);
				bend.row = row;
				bend.box = PADDING;
				bend.width = PADDING;
				row(row).add(bend);
				edge.path.add(bend);
			}
			edge.path.add(edge.bottom);
		}
		// what relates to nothing, below the rest
		int width = ROW;
		for (Node node : this.nodes.values()) {
			if (!joined.contains(node)) {
				if (width + node.width > ROW) {
					this.rows.add(new ArrayList<>());
					width = 0;
				}
				node.row = this.rows.size() - 1;
				this.rows.get(node.row).add(node);
				width += node.width + GAP_X;
			}
		}
	}

	private List<Node> row(int row) {
		while (this.rows.size() <= row) {
			this.rows.add(new ArrayList<>());
		}
		return this.rows.get(row);
	}

	/** Turns the lines around that lead back up, as rows need a direction. */
	private void breakCircles() {
		Set<Node> done = new HashSet<>();
		for (Node node : this.nodes.values()) {
			follow(node, done, new HashSet<>());
		}
	}

	private void follow(Node node, Set<Node> done, Set<Node> path) {
		if (!done.add(node)) {
			return;
		}
		path.add(node);
		for (int i = 0; i < this.edges.size(); i++) {
			Edge edge = this.edges.get(i);
			if (edge.top == node) {
				if (path.contains(edge.bottom)) {
					this.edges.set(i, new Edge(edge.relation, edge.bottom, edge.top));
				}
				else {
					follow(edge.bottom, done, path);
				}
			}
		}
		path.remove(node);
	}

	// ---- where in the row

	private void arrange() {
		for (List<Node> row : this.rows) {
			place(row, (node) -> 0.0);
		}
		// down and up again a few times, each to the middle of those it is joined with
		for (int i = 0; i < 8; i++) {
			boolean down = i % 2 == 0;
			for (int r = 0; r < this.rows.size(); r++) {
				List<Node> row = this.rows.get(down ? r : this.rows.size() - 1 - r);
				Map<Node, Double> middles = new LinkedHashMap<>();
				row.forEach((node) -> middles.put(node, middle(node, down)));
				row.sort(Comparator.comparingDouble(middles::get));
				place(row, middles::get);
			}
		}
		double left = this.rows.stream().flatMap(List::stream).mapToDouble((node) -> node.x).min().orElse(0);
		this.nodes.values().forEach((node) -> node.x -= left - MARGIN);
		this.edges.forEach((edge) -> edge.path.stream().filter((node) -> node.entity == null)
			.forEach((bend) -> bend.x -= left - MARGIN));
	}

	private double middle(Node node, boolean above) {
		List<Node> joined = new ArrayList<>();
		for (Edge edge : this.edges) {
			int at = edge.path.indexOf(node);
			int other = at + (above ? -1 : 1);
			if (at >= 0 && other >= 0 && other < edge.path.size()) {
				joined.add(edge.path.get(other));
			}
		}
		return joined.stream().mapToDouble(Node::middle).average().orElse(node.middle());
	}

	/** Each as close to its wanted middle as its neighbours allow: those that would overlap share the way. */
	private static void place(List<Node> row, Function<Node, Double> wanted) {
		List<double[]> groups = new ArrayList<>();
		double offset = 0;
		for (Node node : row) {
			double[] group = { wanted.apply(node) - node.box / 2.0 - offset, 1 };
			while (!groups.isEmpty() && groups.get(groups.size() - 1)[0] >= group[0]) {
				double[] before = groups.remove(groups.size() - 1);
				double count = before[1] + group[1];
				group = new double[] { (before[0] * before[1] + group[0] * group[1]) / count, count };
			}
			groups.add(group);
			offset += node.width + GAP_X;
		}
		int next = 0;
		offset = 0;
		for (double[] group : groups) {
			for (int i = 0; i < group[1]; i++) {
				Node node = row.get(next++);
				node.x = group[0] + offset;
				offset += node.width + GAP_X;
			}
		}
	}

	// ---- the drawing

	private String draw(String component) {
		for (Node node : this.nodes.values()) {
			ports(node, true);
			ports(node, false);
		}
		Map<Edge, Integer> lanes = new LinkedHashMap<>();
		int y = MARGIN;
		for (int r = 0; r < this.rows.size(); r++) {
			this.tops.add(y);
			y += height(r);
			if (r < this.rows.size() - 1) {
				y += GAP_Y;
				for (Edge edge : this.edges) {
					if (edge.bottom.row == r + 1 && !label(edge).isEmpty()) {
						lanes.put(edge, y + LINE / 2);
						y += LINE;
					}
				}
				y += GAP_Y;
			}
		}
		int width = (int) Math.ceil(this.nodes.values().stream().mapToDouble((node) -> node.x + node.width).max()
			.orElse(0)) + MARGIN;
		for (Edge edge : this.edges) {
			line(edge);
		}
		// the texts on top of every line
		for (Edge edge : this.edges) {
			if (edge.relation.kind() != Kind.IS_A) {
				boolean fromTop = edge.top.entity == edge.relation.from();
				boolean topMany = fromTop ? edge.relation.fromMany() : edge.relation.toMany();
				boolean bottomMany = fromTop ? edge.relation.toMany() : edge.relation.fromMany();
				text("count", edge.topPort + 6, bottom(edge.top) + 16, topMany ? "many" : "1");
				text("count", edge.bottomPort + 6, this.tops.get(edge.bottom.row) - 8, bottomMany ? "many" : "1");
			}
			if (lanes.containsKey(edge)) {
				int lane = lanes.get(edge);
				text("role", x(edge, lane), lane + 5, label(edge));
			}
		}
		this.nodes.values().forEach(this::box);
		width = Math.max(width, rightmostLabel(lanes));
		return "<svg class=\"diagram data\" role=\"group\" aria-label=\"" + SystemDocument.escape("What " + component
				+ " keeps") + "\" viewBox=\"0 0 " + width + " " + (y + MARGIN) + "\" width=\"" + width + "\">" + this.svg
				+ "</svg>";
	}

	private int rightmostLabel(Map<Edge, Integer> lanes) {
		return lanes.entrySet().stream()
			.mapToInt((lane) -> (int) (x(lane.getKey(), lane.getValue()) + label(lane.getKey()).length() * CHARACTER / 2))
			.max().orElse(0) + MARGIN;
	}

	private static String label(Edge edge) {
		return (edge.relation.kind() == Kind.IS_A) ? "is a kind of" : edge.relation.role();
	}

	private int height(int row) {
		return this.rows.get(row).stream().mapToInt((node) -> node.height).max().orElse(0);
	}

	/** Where the lines to this row start to bend, below the highest box of the row above it. */
	private int from(int row) {
		return this.tops.get(row - 1) + height(row - 1) + STRAIGHT;
	}

	private int bottom(Node node) {
		return this.tops.get(node.row) + node.height;
	}

	/** Spreads the lines over the box's upper or lower side, in the order of where they lead. */
	private void ports(Node node, boolean above) {
		List<Edge> joined = new ArrayList<>(
				this.edges.stream().filter((edge) -> (above ? edge.bottom : edge.top) == node).toList());
		joined.sort(Comparator
			.comparingDouble((edge) -> edge.path.get(above ? edge.path.size() - 2 : 1).middle()));
		for (int i = 0; i < joined.size(); i++) {
			double port = node.x + node.box * (i + 1.0) / (joined.size() + 1);
			if (above) {
				joined.get(i).bottomPort = port;
			}
			else {
				joined.get(i).topPort = port;
			}
		}
	}

	private void line(Edge edge) {
		this.svg.append("<path class=\"edge\" d=\"M ").append(round(edge.topPort)).append(' ').append(bottom(edge.top));
		double x = edge.topPort;
		for (int i = 1; i < edge.path.size(); i++) {
			Node node = edge.path.get(i);
			int from = from(node.row);
			int to = this.tops.get(node.row) - STRAIGHT;
			double next = (node == edge.bottom) ? edge.bottomPort : node.middle();
			int middle = (from + to) / 2;
			this.svg.append(" V ").append(from).append(" C ").append(round(x)).append(' ').append(middle).append(", ")
				.append(round(next)).append(' ').append(middle).append(", ").append(round(next)).append(' ').append(to);
			x = next;
		}
		this.svg.append(" V ").append(this.tops.get(edge.bottom.row)).append("\"><title>").append(SystemDocument.escape(title(edge.relation))).append("</title></path>");
	}

	private static String title(Relation relation) {
		return relation.from().name + ": " + relation.text(relation.to().name);
	}

	/** Where the last piece of the line is at this height. */
	private double x(Edge edge, int y) {
		double start = (edge.path.size() == 2) ? edge.topPort : edge.path.get(edge.path.size() - 2).middle();
		int from = from(edge.bottom.row);
		double wanted = (y - from) / (double) (this.tops.get(edge.bottom.row) - STRAIGHT - from);
		double low = 0;
		double high = 1;
		for (int i = 0; i < 20; i++) {
			double t = (low + high) / 2;
			double reached = 1.5 * t * (1 - t) * (1 - t) + 1.5 * t * t * (1 - t) + t * t * t;
			if (reached < wanted) {
				low = t;
			}
			else {
				high = t;
			}
		}
		double along = low * low * (3 - 2 * low);
		return start + (edge.bottomPort - start) * along;
	}

	private void box(Node node) {
		int top = this.tops.get(node.row);
		double middle = node.middle();
		for (int i = 0; i < node.loops.size(); i++) {
			Relation loop = node.loops.get(i);
			double right = node.x + node.box;
			int y = top + TITLE / 2 + i * 2 * LINE;
			this.svg.append("<path class=\"edge\" d=\"M ").append(round(right)).append(' ').append(y)
				.append(" h 12 q 10 0 10 10 v 10 q 0 10 -10 10 h -12\"><title>")
				.append(SystemDocument.escape(title(loop))).append("</title></path>");
			text("count", right + 30, y + LINE, loopText(loop));
		}
		if (node.foreign) {
			this.svg.append("<a href=\"").append(SystemDocument.escape(node.entity.component))
				.append(".html#entities\">");
		}
		this.svg.append("<g").append(node.entity.part ? " class=\"part\"" : "").append("><rect class=\"node")
			.append(node.foreign ? " other" : "").append("\" x=\"").append(round(node.x)).append("\" y=\"").append(top)
			.append("\" width=\"").append(node.box).append("\" height=\"").append(node.height).append("\" rx=\"")
			.append(node.entity.part ? 14 : 3).append("\"/>");
		text("", middle, top + 22, node.entity.name);
		if (node.foreign) {
			text("small", middle, top + TITLE + 8, subtitle(node));
		}
		else if (!node.shown().isEmpty()) {
			this.svg.append("<path class=\"rule\" d=\"M ").append(round(node.x)).append(' ').append(top + TITLE)
				.append(" h ").append(node.box).append("\"/>");
			int y = top + TITLE + LINE;
			for (Attribute attribute : node.shown()) {
				text("field", node.x + PADDING, y, attribute.name());
				text("kind", node.x + node.box - PADDING, y, attribute.kind());
				y += LINE;
			}
			if (node.hidden() > 0) {
				text("field more", node.x + PADDING, y, "and " + node.hidden() + " more");
			}
		}
		this.svg.append("</g>");
		if (node.foreign) {
			this.svg.append("</a>");
		}
	}

	private void text(String style, double x, int y, String text) {
		this.svg.append("<text").append(style.isEmpty() ? "" : " class=\"" + style + "\"").append(" x=\"")
			.append(round(x)).append("\" y=\"").append(y).append("\">").append(SystemDocument.escape(text))
			.append("</text>");
	}

	private static long round(double value) {
		return Math.round(value);
	}

	/**
	 * A box, or without an entity, a bend in a line.
	 */
	private static final class Node {

		final Entity entity;

		final boolean foreign;

		final List<Relation> loops = new ArrayList<>();

		int row;

		double x;

		/** How wide the box is, and how wide it is with the loops next to it. */
		int box;

		int width;

		int height;

		Node(Entity entity, boolean foreign) {
			this.entity = entity;
			this.foreign = foreign;
		}

		double middle() {
			return this.x + this.box / 2.0;
		}

		List<Attribute> shown() {
			List<Attribute> attributes = this.entity.attributes;
			return (attributes.size() > MOST_FIELDS) ? attributes.subList(0, MOST_FIELDS - 1) : attributes;
		}

		int hidden() {
			return this.entity.attributes.size() - shown().size();
		}

	}

	/**
	 * A line between two boxes, and its way through the rows between them.
	 */
	private static final class Edge {

		final Relation relation;

		final Node top;

		final Node bottom;

		final List<Node> path = new ArrayList<>();

		double topPort;

		double bottomPort;

		Edge(Relation relation, Node top, Node bottom) {
			this.relation = relation;
			this.top = top;
			this.bottom = bottom;
		}

	}

}
