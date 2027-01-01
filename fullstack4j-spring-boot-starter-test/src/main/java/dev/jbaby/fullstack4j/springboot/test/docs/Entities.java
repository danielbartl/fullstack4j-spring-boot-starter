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
import java.lang.annotation.Annotation;
import java.lang.reflect.AnnotatedElement;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;
import java.lang.reflect.WildcardType;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import dev.jbaby.fullstack4j.springboot.test.docs.Sources.Component;

/**
 * What each component keeps, read from its compiled classes: the JPA entities and MongoDB
 * documents, their fields, and how they relate. A relation is one the code states: an association,
 * a part embedded in its entity, or another entity's id.
 * <p>
 * An id is recognized by its own type, such as {@code OrderId}, or by its field: {@code orderId}
 * keeps the id of {@code Order} or {@code OrderEntity} when it has the same type. A field named
 * otherwise, such as {@code createdBy}, stays a plain field, as nothing says what it points to.
 * </p>
 *
 * @author Daniel Bartl
 */
final class Entities {

	/** Both of JPA's packages, as applications being recovered may still use the older one. */
	private static final List<String> ANNOTATIONS = List.of("jakarta.persistence.", "javax.persistence.",
			"org.springframework.data.");

	private static final Map<String, String> KINDS = Map.ofEntries(Map.entry("String", "text"),
			Map.entry("char", "text"), Map.entry("Character", "text"), Map.entry("boolean", "yes/no"),
			Map.entry("Boolean", "yes/no"), Map.entry("LocalDate", "date"), Map.entry("LocalTime", "time"),
			Map.entry("Instant", "date and time"), Map.entry("LocalDateTime", "date and time"),
			Map.entry("OffsetDateTime", "date and time"), Map.entry("ZonedDateTime", "date and time"),
			Map.entry("Date", "date and time"), Map.entry("Timestamp", "date and time"), Map.entry("byte[]", "bytes"),
			Map.entry("Blob", "bytes"), Map.entry("Binary", "bytes"));

	/** More values than this say nothing to a reader, such as a list of all countries. */
	private static final int MOST_VALUES = 12;

	private final String basePackage;

	private final Map<Class<?>, Entity> entities = new LinkedHashMap<>();

	private final Map<String, List<Entity>> drawn = new LinkedHashMap<>();

	private Entities(String basePackage) {
		this.basePackage = basePackage;
	}

	static Entities of(Sources sources) {
		Entities entities = new Entities(sources.basePackage);
		for (Component component : sources.components.values()) {
			for (Class<?> type : classes(sources.basePackage, component)) {
				if (isEntity(type)) {
					entities.entities.put(type, new Entity(type, component.name, false));
				}
			}
		}
		// the relations need every entity
		for (Entity entity : List.copyOf(entities.entities.values())) {
			List<Entity> drawn = entities.drawn.computeIfAbsent(entity.component, (name) -> new ArrayList<>());
			drawn.add(entity);
			entities.read(entity, drawn);
		}
		return entities;
	}

	/** The component's entities, each followed by its parts; none when it has no compiled entity. */
	List<Entity> of(Component component) {
		return this.drawn.getOrDefault(component.name, List.of());
	}

	private void read(Entity entity, List<Entity> drawn) {
		Class<?> parent = entity.type.getSuperclass();
		if (parent != null && this.entities.containsKey(parent)) {
			entity.relations.add(new Relation(entity, "", this.entities.get(parent), false, false, Kind.IS_A, null));
		}
		try {
			for (Field field : fields(entity.type)) {
				read(entity, field, drawn);
			}
		}
		catch (LinkageError ex) {
			// a field's class is missing from the classpath: what was read until here still holds
		}
	}

	private void read(Entity entity, Field field, List<Entity> drawn) {
		List<Annotation> annotations = annotations(field);
		if (has(annotations, "Transient", "Version")) {
			return;
		}
		boolean many = isMany(field.getType());
		Class<?> type = many ? element(field.getGenericType()) : field.getType();
		String label = words(field.getName());
		Entity target = this.entities.get(type);
		boolean isId = has(annotations, "Id");
		if (target != null) {
			String mappedBy = mappedBy(annotations);
			boolean fromMany = has(annotations, "ManyToOne", "ManyToMany", "DBRef", "DocumentReference");
			entity.relations.add(new Relation(entity, label, target, fromMany, many, Kind.HOLDS, mappedBy));
			return;
		}
		Entity referenced = referenced(entity, field.getName(), type, isId);
		if (referenced != null) {
			boolean fromMany = many || !(isId || isUnique(annotations));
			entity.relations.add(new Relation(entity, words(field.getName().replaceFirst("(?<=[a-z0-9])Ids?$", "")),
					referenced, fromMany, many, Kind.BY_ID, null));
			return;
		}
		if (isPart(entity, type, annotations)) {
			Entity part = drawn.stream().filter((known) -> known.type == type).findFirst().orElse(null);
			if (part == null) {
				part = new Entity(type, entity.component, true);
				drawn.add(part);
				read(part, drawn);
			}
			entity.relations.add(new Relation(entity, label, part, false, many, Kind.HOLDS, null));
			return;
		}
		if (!(isId && field.getName().equals("id"))) {
			entity.attributes.add(new Attribute(label, (many ? "list of " : "") + kind(type), values(type)));
		}
	}

	/** The entity whose id the field keeps: by the id's own type, or else by the field's name. */
	private Entity referenced(Entity entity, String field, Class<?> type, boolean isId) {
		List<Entity> candidates;
		if (isOurs(type) && !type.isEnum()) {
			candidates = this.entities.values().stream().filter((other) -> id(other.type) == type).toList();
			if (isId && candidates.contains(entity)) {
				return null;
			}
		}
		else {
			if (!field.matches(".*[a-z0-9]Ids?")) {
				return null;
			}
			String name = field.replaceFirst("Ids?$", "");
			candidates = this.entities.values().stream()
				.filter((other) -> other.simpleName().equalsIgnoreCase(name))
				.filter((other) -> id(other.type) == null || boxed(id(other.type)) == boxed(type))
				.toList();
		}
		List<Entity> own = candidates.stream().filter((other) -> other.component.equals(entity.component)).toList();
		// two components may each have an entity of this name, and then nothing says which one it is
		return (own.size() == 1) ? own.get(0) : (candidates.size() == 1) ? candidates.get(0) : null;
	}

	/** Whether the class is kept inside its entity, with fields of its own. */
	private boolean isPart(Entity entity, Class<?> type, List<Annotation> annotations) {
		if (!isOurs(type) || type.isEnum() || has(annotations, "Id", "EmbeddedId", "Convert")) {
			return false;
		}
		boolean jpa = Stream.<Class<?>>iterate(entity.type, Objects::nonNull, Class::getSuperclass)
			.anyMatch((above) -> has(List.of(above.getAnnotations()), "Entity", "Embeddable"));
		return !jpa || has(annotations, "Embedded") || has(List.of(type.getAnnotations()), "Embeddable");
	}

	private boolean isOurs(Class<?> type) {
		return !type.isArray() && type.getName().startsWith(this.basePackage + ".");
	}

	private static List<Class<?>> classes(String basePackage, Component component) {
		if (!component.exists()) {
			return List.of();
		}
		ClassLoader loader = Optional.ofNullable(Thread.currentThread().getContextClassLoader())
			.orElse(Entities.class.getClassLoader());
		List<Class<?>> classes = new ArrayList<>();
		try (Stream<Path> files = Files.walk(component.packageDirectory)) {
			files.map((file) -> component.packageDirectory.relativize(file).toString())
				.filter((file) -> file.endsWith(".java") && !file.endsWith("-info.java"))
				.map((file) -> file.substring(0, file.length() - ".java".length()).replaceAll("[/\\\\]", "."))
				.sorted()
				.forEach((name) -> {
					try {
						Class<?> type = Class.forName(basePackage + "." + component.name + "." + name, false, loader);
						classes.add(type);
						classes.addAll(List.of(type.getDeclaredClasses()));
					}
					catch (ClassNotFoundException | LinkageError ex) {
						// not compiled, or a class it needs is not on the classpath
					}
				});
		}
		catch (IOException ex) {
			throw new UncheckedIOException(ex);
		}
		return classes;
	}

	private static boolean isEntity(Class<?> type) {
		return has(List.of(type.getAnnotations()), "Entity", "Document");
	}

	/** The fields that are kept: the class's own, then those it inherits, up to another entity. */
	private static List<Field> fields(Class<?> type) {
		List<Field> fields = new ArrayList<>();
		for (Class<?> above = type; above != null && above != Object.class; above = above.getSuperclass()) {
			if (above != type && isEntity(above)) {
				break;
			}
			for (Field field : above.getDeclaredFields()) {
				if (!Modifier.isStatic(field.getModifiers()) && !Modifier.isTransient(field.getModifiers())
						&& !field.isSynthetic()) {
					fields.add(field);
				}
			}
		}
		return fields;
	}

	private static Class<?> id(Class<?> type) {
		try {
			for (Class<?> above = type; above != null; above = above.getSuperclass()) {
				for (Field field : above.getDeclaredFields()) {
					if (has(annotations(field), "Id", "EmbeddedId")) {
						return field.getType();
					}
				}
			}
		}
		catch (LinkageError ex) {
			// unknown, as if it had none
		}
		return null;
	}

	/** The field's annotations and its getter's, where older applications put them. */
	private static List<Annotation> annotations(Field field) {
		List<Annotation> annotations = new ArrayList<>(List.of(field.getAnnotations()));
		String name = Character.toUpperCase(field.getName().charAt(0)) + field.getName().substring(1);
		for (String getter : List.of("get" + name, "is" + name)) {
			try {
				AnnotatedElement method = field.getDeclaringClass().getDeclaredMethod(getter);
				annotations.addAll(List.of(method.getAnnotations()));
			}
			catch (NoSuchMethodException ex) {
				// then the field has them
			}
		}
		return annotations;
	}

	private static boolean has(List<Annotation> annotations, String... names) {
		return annotations.stream().map((annotation) -> annotation.annotationType()).anyMatch(
				(type) -> ANNOTATIONS.stream().anyMatch(type.getName()::startsWith)
						&& List.of(names).contains(type.getSimpleName()));
	}

	private static String mappedBy(List<Annotation> annotations) {
		return annotations.stream().map((annotation) -> value(annotation, "mappedBy"))
			.filter((value) -> value instanceof String text && !text.isEmpty())
			.map(String.class::cast)
			.findFirst()
			.orElse(null);
	}

	private static boolean isUnique(List<Annotation> annotations) {
		return annotations.stream().anyMatch((annotation) -> Boolean.TRUE.equals(value(annotation, "unique")));
	}

	private static Object value(Annotation annotation, String attribute) {
		try {
			Method method = annotation.annotationType().getMethod(attribute);
			return method.invoke(annotation);
		}
		catch (ReflectiveOperationException ex) {
			return null;
		}
	}

	private static boolean isMany(Class<?> type) {
		return Collection.class.isAssignableFrom(type) || Map.class.isAssignableFrom(type)
				|| type.isArray() && !type.getComponentType().isPrimitive();
	}

	/** What the collection, map or array holds; a map's values. */
	private static Class<?> element(Type type) {
		if (type instanceof Class<?> array && array.isArray()) {
			return array.getComponentType();
		}
		if (type instanceof ParameterizedType parameterized) {
			Type[] arguments = parameterized.getActualTypeArguments();
			Type last = arguments[arguments.length - 1];
			if (last instanceof WildcardType wildcard) {
				last = wildcard.getUpperBounds()[0];
			}
			if (last instanceof ParameterizedType nested) {
				last = nested.getRawType();
			}
			if (last instanceof Class<?> element) {
				return element;
			}
		}
		return Object.class;
	}

	private static Class<?> boxed(Class<?> type) {
		return java.lang.invoke.MethodType.methodType(type).wrap().returnType();
	}

	private static String kind(Class<?> type) {
		if (type.isEnum()) {
			return "choice";
		}
		if (type != char.class && type != boolean.class && type.isPrimitive() || Number.class.isAssignableFrom(type)) {
			return "number";
		}
		if (type == Object.class) {
			return "values";
		}
		String name = type.getSimpleName();
		return KINDS.getOrDefault(name, words(name).toLowerCase(Locale.ROOT));
	}

	private static List<String> values(Class<?> type) {
		if (!type.isEnum()) {
			return List.of();
		}
		// the names alone, as the values themselves would run the application's code
		List<String> values = Arrays.stream(type.getFields()).filter(Field::isEnumConstant)
			.map((constant) -> words(constant.getName())).toList();
		return (values.size() > MOST_VALUES) ? List.of() : values;
	}

	/** {@code createdAt} and {@code CREATED_AT} as "Created at"; an abbreviation stays as it is. */
	static String words(String name) {
		boolean constant = name.equals(name.toUpperCase(Locale.ROOT));
		String text = Arrays.stream(name.split("_+|(?<=[a-z0-9])(?=[A-Z])|(?<=[A-Z])(?=[A-Z][a-z])"))
			.filter((word) -> !word.isEmpty())
			.map((word) -> constant || !word.matches("[A-Z]{2,}[0-9]*") ? word.toLowerCase(Locale.ROOT) : word)
			.collect(Collectors.joining(" "));
		return text.isEmpty() ? name : Character.toUpperCase(text.charAt(0)) + text.substring(1);
	}

	enum Kind {

		HOLDS, BY_ID, IS_A

	}

	/**
	 * A field that holds a value: its name, its kind, and the values of a choice.
	 */
	record Attribute(String name, String kind, List<String> values) {

		@Override
		public String toString() {
			return this.name + " (" + (this.values.isEmpty() ? this.kind : String.join(", ", this.values)) + ")";
		}

	}

	/**
	 * How one entity relates to another, as the field of the first says.
	 *
	 * @param label the field
	 * @param fromMany whether several of {@code from} may share one {@code to}
	 * @param toMany whether one {@code from} may have several {@code to}
	 * @param mappedBy the field of the other side that keeps the relation, if this side doesn't
	 */
	record Relation(Entity from, String label, Entity to, boolean fromMany, boolean toMany, Kind kind,
			String mappedBy) {

		/** The field, unless it only repeats the other's name. */
		String role() {
			String role = this.label.toLowerCase(Locale.ROOT);
			String name = this.to.name.toLowerCase(Locale.ROOT);
			boolean repeats = Stream.of(name, name + "s", name + "es", name.replaceFirst("y$", "ies"))
				.anyMatch((text) -> text.equals(role) || text.endsWith(" " + role));
			return repeats ? "" : this.label;
		}

		/** Whether the other side draws the line already. */
		boolean isInverse() {
			return this.mappedBy != null && this.to.relations.stream()
				.anyMatch((relation) -> relation.to == this.from && relation.label.equals(words(this.mappedBy)));
		}

		/** What it says about {@code from}, such as "many Line" or "one Shelf, as Picked from". */
		String text(String otherName) {
			if (this.kind == Kind.IS_A) {
				return "a kind of " + otherName;
			}
			return (this.toMany ? "many " : "one ") + otherName + (role().isEmpty() ? "" : ", as " + role())
					+ ((this.kind != Kind.BY_ID) ? "" : this.toMany ? ", by their ids" : ", by its id");
		}

	}

	/**
	 * An entity, or a part of one, with what it keeps.
	 */
	static final class Entity {

		final Class<?> type;

		final String component;

		final boolean part;

		final String name;

		final List<Attribute> attributes = new ArrayList<>();

		final List<Relation> relations = new ArrayList<>();

		Entity(Class<?> type, String component, boolean part) {
			this.type = type;
			this.component = component;
			this.part = part;
			this.name = words(simpleName());
		}

		/** The class's name without the {@code Entity} that some applications add to it. */
		private String simpleName() {
			return this.type.getSimpleName().replaceFirst("(?<=.)Entity$", "");
		}

		/** The class's name as the code writes it, such as {@code Order.Line}. */
		String className() {
			return this.type.getName().substring(this.type.getPackageName().length() + 1).replace('$', '.');
		}

	}

}
