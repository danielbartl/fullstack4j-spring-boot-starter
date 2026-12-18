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
package dev.jbaby.fullstack4j.springboot.test;

import java.io.Serializable;
import java.util.Arrays;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

import com.enofex.taikai.Taikai;
import com.enofex.taikai.core.TaikaiRule;
import com.tngtech.archunit.base.DescribedPredicate;
import com.tngtech.archunit.core.domain.Dependency;
import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.domain.JavaConstructorCall;
import com.tngtech.archunit.core.domain.JavaMethod;
import com.tngtech.archunit.core.domain.JavaModifier;
import com.tngtech.archunit.core.domain.properties.CanBeAnnotated;
import com.tngtech.archunit.lang.ArchCondition;
import com.tngtech.archunit.lang.ArchRule;
import com.tngtech.archunit.lang.ConditionEvents;
import org.apache.wicket.Component;

import static com.tngtech.archunit.core.domain.JavaClass.Predicates.assignableTo;
import static com.tngtech.archunit.core.domain.JavaClass.Predicates.resideInAnyPackage;
import static com.tngtech.archunit.lang.SimpleConditionEvent.violated;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.methods;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noFields;

/**
 * The rules every fullstack4j application follows, checked with
 * <a href="https://github.com/enofex/taikai">Taikai</a>.
 * <p>
 * A fullstack4j application is built from business components (BCs) in Adam Bien's
 * boundary-control-entity (BCE) pattern, on Spring Modulith. A BC is a direct subpackage of the
 * application's package and a Spring Modulith module. Its {@code boundary} is where the outside
 * reaches it: pages, endpoints, listeners, schedules, and a facade that carries the transactions and
 * the authorization. Its {@code control} holds the logic, its {@code entity} the persistent types and
 * records with their behaviour. Other BCs call its control and use its entity, never its boundary.
 * </p>
 * <p>
 * Spring Modulith's {@code ApplicationModules.verify()} keeps BCs free of cycles and to the types
 * each one exposes as a named interface. These rules check the BCE shape it leaves alone. Run both:
 * </p>
 * <pre class="code">
 * class ArchitectureTests {
 *
 *     &#064;Test
 *     void componentsUseOnlyWhatOthersExpose() {
 *         ApplicationModules.of(ShopApplication.class).verify();
 *     }
 *
 *     &#064;Test
 *     void followsTheFullstack4jRules() {
 *         Fullstack4jRules.builder(ShopApplication.class)
 *             .build()
 *             .checkAll();
 *     }
 * }
 * </pre>
 * <p>
 * The rules:
 * </p>
 * <ul>
 * <li>A BC is named after a business capability, as one lowercase word, and holds only
 * {@code boundary}, {@code control} and {@code entity}; its base package holds only its
 * {@code package-info.java}, the spec.</li>
 * <li>Within a BC, dependencies point from boundary to control to entity, never back.</li>
 * <li>Other BCs use a BC's control and entity, never its boundary; an entity uses only other
 * entities. The application's root package, which assembles the application, may use any BC. A
 * layout BC, named to {@link #builder(Class, String...)}, lends its boundary to other BCs' pages.</li>
 * <li>Transactions, authorization, listeners and schedules live in the boundary.</li>
 * <li>MongoDB documents, JPA entities and repositories live in {@code entity}.</li>
 * <li>Wicket components live in a boundary, use no repositories, Spring Data, JPA or MongoDB
 * driver, hold no documents, JPA entities or records that aren't {@link Serializable}, and carry no
 * Spring annotations, which only take effect on Spring beans.</li>
 * <li>An {@code @ApplicationModuleListener} listens to a record, never to a document or a JPA
 * entity, and only the BC that owns an event creates it.</li>
 * <li>No class is named {@code *Service}, {@code *Impl}, {@code *Manager}, {@code *Creator},
 * {@code *Control} or {@code *Dto}.</li>
 * <li>No field is injected with {@code @Autowired}, and no method calls its own
 * {@code @Transactional}, {@code @Async} or listener methods, which would bypass Spring's proxy.</li>
 * <li>Every public method of a boundary's facade has a caller in the application, such as a page;
 * entry points the framework calls, such as listeners, schedules, MCP tools and controllers, are
 * exempt.</li>
 * <li>Sample data stays in test code: no class uses Datafaker, which the test starter brings.</li>
 * <li>No test is {@code @Disabled}.</li>
 * </ul>
 * <p>
 * Each violation names the class, the fullstack4j rules also say how to fix it, and
 * {@link Taikai#checkAll()} reports them all in one run. The builder is an ordinary
 * {@link Taikai.Builder}: add rules of your own to it, or exclude classes from every rule with
 * {@link Taikai.Builder#excludeClasses(String...)}. The rules pass on an application that has
 * nothing to check yet, such as a freshly generated one, and need neither MongoDB nor JPA on the
 * classpath. Leave {@link Taikai.Builder#failOnEmpty(boolean) failOnEmpty} off, since some of
 * Taikai's own rules would then fail there.
 * </p>
 *
 * @author Daniel Bartl
 */
public final class Fullstack4jRules {

	static final String BOUNDARY = "boundary";

	static final String CONTROL = "control";

	static final String ENTITY = "entity";

	private static final List<String> LAYERS = List.of(BOUNDARY, CONTROL, ENTITY);

	// bce's forbidden component names, and the technical layers fullstack4j always refused
	private static final Set<String> TECHNICAL_NAMES = Set.of("api", "app", "base", "boundary", "common",
			"config", "control", "core", "data", "domain", "dto", "entity", "helpers", "impl", "infrastructure",
			"internal", "logic", "model", "persistence", "repository", "service", "services", "shared", "ui",
			"util", "utils", "view", "web");

	private static final String ACTIVITY_SUFFIX = ".*(management|processing|handling|service)";

	private static final String DOCUMENT = "org.springframework.data.mongodb.core.mapping.Document";

	private static final String JPA_ENTITY = "jakarta.persistence.Entity";

	private static final String REPOSITORY = "org.springframework.data.repository.Repository";

	private static final String LISTENER = "org.springframework.modulith.events.ApplicationModuleListener";

	private static final List<String> SPRING_BEAN_ANNOTATIONS = List.of(
			"org.springframework.stereotype.Component",
			"org.springframework.transaction.annotation.Transactional",
			"jakarta.transaction.Transactional",
			"org.springframework.scheduling.annotation.Async",
			"org.springframework.scheduling.annotation.Scheduled",
			"org.springframework.context.event.EventListener",
			"org.springframework.cache.annotation.Cacheable",
			"org.springframework.cache.annotation.CachePut",
			"org.springframework.cache.annotation.CacheEvict");

	// what only the boundary carries, the most specific first: a listener is transactional, too
	private static final List<String> BOUNDARY_ANNOTATIONS = List.of(
			LISTENER,
			"org.springframework.transaction.event.TransactionalEventListener",
			"org.springframework.context.event.EventListener",
			"org.springframework.scheduling.annotation.Scheduled",
			"org.springframework.transaction.annotation.Transactional",
			"jakarta.transaction.Transactional",
			"org.springframework.security.access.prepost.PreAuthorize",
			"org.springframework.security.access.prepost.PostAuthorize",
			"org.springframework.security.access.annotation.Secured",
			"jakarta.annotation.security.RolesAllowed");

	private Fullstack4jRules() {
	}

	/**
	 * Returns a Taikai builder that checks the fullstack4j rules on the application's package and
	 * everything below it, test classes excluded except for the rule on {@code @Disabled}.
	 * @param applicationClass the {@code @SpringBootApplication} class, whose package holds the
	 * business components
	 * @param layoutComponents business components whose boundary holds the layout and the UI pieces
	 * that other components' pages share, such as a base page; their boundary is the only one other
	 * components' boundaries may use
	 * @return a builder holding the rules, ready to {@link Taikai.Builder#build() build} or to extend
	 */
	public static Taikai.Builder builder(Class<?> applicationClass, String... layoutComponents) {
		Objects.requireNonNull(applicationClass, "applicationClass");
		String base = applicationClass.getPackageName();
		if (base.isEmpty()) {
			throw new IllegalArgumentException(applicationClass.getName() + " is in the default package");
		}
		return Taikai.builder()
			.namespace(base)
			.java((java) -> java
				.naming((naming) -> naming
					.classesShouldNotMatch(".*(Service|Impl|Manager|Creator|Control|Dto)")))
			.spring((spring) -> spring
				.noAutowiredFields()
				.noSelfInvocationOfProxiedMethods())
			.test((test) -> test
				.junit((junit) -> junit
					.classesShouldNotBeAnnotatedWithDisabled()
					.methodsShouldNotBeAnnotatedWithDisabled()))
			.addRules(rules(base, Set.of(layoutComponents)).stream().map(TaikaiRule::of).toList());
	}

	static List<ArchRule> rules(String base) {
		return rules(base, Set.of());
	}

	static List<ArchRule> rules(String base, Set<String> layoutComponents) {
		return List.of(componentsAreBusinessCapabilities(base), componentsKeepOnlyTheirSpecAtTheTop(base),
				layersPointDownward(base), componentsMeetThroughControlAndEntity(base, layoutComponents),
				theBoundaryIsTheEntryPoint(base), persistenceLivesInTheEntity(base),
				wicketComponentsLiveInTheBoundary(base), wicketComponentsReachDataThroughAFacade(),
				listenersHearRecords(), onlyTheOwningComponentCreatesItsEvents(base),
				wicketComponentsHoldNoPersistentObjects(), wicketComponentsAreNotSpringBeans(),
				facadeMethodsHaveACaller(base), sampleDataStaysInTests());
	}

	static ArchRule facadeMethodsHaveACaller(String base) {
		return methods()
			.that(areFacadeOperations(base))
			.should(new ArchCondition<JavaMethod>("be called from elsewhere in the application") {
				@Override
				public void check(JavaMethod method, ConditionEvents events) {
					boolean called = method.getAccessesToSelf()
						.stream()
						.anyMatch((access) -> !access.getOriginOwner().equals(method.getOwner()));
					if (!called) {
						events.add(violated(method, method.getFullName() + " is a public method of the facade "
								+ method.getOwner().getSimpleName() + " that nothing calls"));
					}
				}
			})
			.because("a facade offers what the component's pages, listeners or tools use; an operation "
					+ "nobody calls is either missing its caller, or the spec promises something nobody asked "
					+ "for: add the page or delete the method, and its operation in the spec")
			.allowEmptyShould(true);
	}

	static ArchRule sampleDataStaysInTests() {
		return noClasses()
			.should().dependOnClassesThat().resideInAPackage("net.datafaker..")
			.because("Datafaker comes with the test starter for sample data and isn't shipped: generate sample "
					+ "data in test code and create it through the facades")
			.allowEmptyShould(true);
	}

	static ArchRule componentsAreBusinessCapabilities(String base) {
		return classes()
			.should(new ArchCondition<JavaClass>("be in the root package or in a business component's "
					+ "boundary, control or entity") {
				@Override
				public void check(JavaClass type, ConditionEvents events) {
					String[] segments = segments(type, base);
					if (segments.length == 0) {
						return;
					}
					String component = segments[0];
					if (!component.matches("[a-z][a-z0-9]*") || TECHNICAL_NAMES.contains(component)
							|| component.matches(ACTIVITY_SUFFIX)) {
						events.add(violated(type, type.getName() + " is in component " + component
								+ ", which isn't named after a business capability"));
					}
					else if (segments.length > 1 && !LAYERS.contains(segments[1])) {
						events.add(violated(type, type.getName() + " is in " + component + "." + segments[1]
								+ ", but a business component holds only " + component + ".boundary, "
								+ component + ".control and " + component + ".entity"));
					}
				}
			})
			.because("a business component is one capability, named as one lowercase word such as ordering "
					+ "or billing, never after a layer or an activity, and split into boundary, control and "
					+ "entity")
			.allowEmptyShould(true);
	}

	static ArchRule componentsKeepOnlyTheirSpecAtTheTop(String base) {
		return classes()
			.that(areInAComponentsBasePackage(base))
			.and().doNotHaveSimpleName("package-info")
			.should(new ArchCondition<JavaClass>("be in the component's boundary, control or entity") {
				@Override
				public void check(JavaClass type, ConditionEvents events) {
					events.add(violated(type, type.getName() + " is in the base package of "
							+ componentOf(type, base) + ", which holds only its package-info.java"));
				}
			})
			.because("a business component's base package holds its spec; pages and facades go in boundary, "
					+ "logic in control, persistent types, records and events in entity")
			.allowEmptyShould(true);
	}

	static ArchRule layersPointDownward(String base) {
		return classes()
			.should(new ArchCondition<JavaClass>("depend on their own component's lower layers only") {
				@Override
				public void check(JavaClass type, ConditionEvents events) {
					String component = componentOf(type, base);
					String layer = layerOf(type, base);
					if (layer.isEmpty()) {
						return;
					}
					Set<String> reported = new HashSet<>();
					for (Dependency dependency : type.getDirectDependenciesFromSelf()) {
						JavaClass target = dependency.getTargetClass();
						String used = layerOf(target, base);
						if (component.equals(componentOf(target, base)) && !used.isEmpty()
								&& LAYERS.indexOf(used) < LAYERS.indexOf(layer) && reported.add(target.getName())) {
							events.add(violated(dependency, type.getName() + " in " + layer + " uses "
									+ target.getName() + " in " + used));
						}
					}
				}
			})
			.because("within a business component dependencies point from boundary to control to entity; "
					+ "move what the lower layer needs down, or let the boundary pass it in")
			.allowEmptyShould(true);
	}

	static ArchRule componentsMeetThroughControlAndEntity(String base, Set<String> layoutComponents) {
		return classes()
			.should(new ArchCondition<JavaClass>("use another business component's control and entity only") {
				@Override
				public void check(JavaClass type, ConditionEvents events) {
					String component = componentOf(type, base);
					if (component.isEmpty()) {
						return;
					}
					String layer = layerOf(type, base);
					Set<String> reported = new HashSet<>();
					for (Dependency dependency : type.getDirectDependenciesFromSelf()) {
						JavaClass target = dependency.getTargetClass();
						String other = componentOf(target, base);
						String used = layerOf(target, base);
						if (other.isEmpty() || other.equals(component) || used.isEmpty()
								|| reported.contains(target.getName())) {
							continue;
						}
						if (used.equals(BOUNDARY)
								&& !(layoutComponents.contains(other) && layer.equals(BOUNDARY))) {
							reported.add(target.getName());
							events.add(violated(dependency, type.getName() + " uses " + target.getName()
									+ ", the boundary of " + other));
						}
						else if (layer.equals(ENTITY) && !used.equals(ENTITY)) {
							reported.add(target.getName());
							events.add(violated(dependency, type.getName() + " is an entity and uses "
									+ target.getName() + " in the " + used + " of " + other));
						}
					}
				}
			})
			.because("a business component's boundary is where the outside reaches it, never another "
					+ "component: call its control and use its entity, and let an entity use only entities")
			.allowEmptyShould(true);
	}

	static ArchRule theBoundaryIsTheEntryPoint(String base) {
		return classes()
			.that(areInALayer(base, CONTROL, ENTITY))
			.should(new ArchCondition<JavaClass>("declare no transactions, authorization, listeners or "
					+ "schedules") {
				@Override
				public void check(JavaClass type, ConditionEvents events) {
					report(type, type.getName(), events);
					for (JavaMethod method : type.getMethods()) {
						report(method, method.getFullName(), events);
					}
				}

				private void report(CanBeAnnotated element, String name, ConditionEvents events) {
					BOUNDARY_ANNOTATIONS.stream()
						.filter((annotation) -> carries(element, annotation))
						.findFirst()
						.ifPresent((annotation) -> events.add(violated(element, name + " is annotated with @"
								+ simpleName(annotation) + ", which belongs in the boundary")));
				}
			})
			.because("the boundary is where a request, an event or a schedule enters a business component; "
					+ "it opens the transaction and checks who may do what, and control and entity run inside")
			.allowEmptyShould(true);
	}

	static ArchRule persistenceLivesInTheEntity(String base) {
		return classes()
			.that().areAnnotatedWith(DOCUMENT)
			.or().areAnnotatedWith(JPA_ENTITY)
			.or(assignableTo(REPOSITORY))
			.should().resideInAPackage(base + ".*.entity..")
			.because("documents, JPA entities and repositories belong to one business component's entity; "
					+ "give other components a record or an event instead")
			.allowEmptyShould(true);
	}

	static ArchRule wicketComponentsLiveInTheBoundary(String base) {
		return classes()
			.that().areAssignableTo(Component.class)
			.and(areInALayer(base, CONTROL, ENTITY).or(areInAComponentsBasePackage(base)))
			.should(new ArchCondition<JavaClass>("be in a boundary") {
				@Override
				public void check(JavaClass type, ConditionEvents events) {
					events.add(violated(type, type.getName() + " is a Wicket component outside the boundary of "
							+ componentOf(type, base)));
				}
			})
			.because("pages and their components are where people reach a business component")
			.allowEmptyShould(true);
	}

	static ArchRule wicketComponentsReachDataThroughAFacade() {
		return noClasses()
			.that().areAssignableTo(Component.class)
			.should().dependOnClassesThat(assignableTo(REPOSITORY)
				.or(resideInAnyPackage("org.springframework.data..", "com.mongodb..", "org.bson..",
						"jakarta.persistence..", "org.hibernate.."))
				.as("are repositories or belong to Spring Data, JPA or the MongoDB driver"))
			.because("pages reach data only through their boundary's facade, which holds the transaction")
			.allowEmptyShould(true);
	}

	static ArchRule listenersHearRecords() {
		return methods()
			.that(areListeners())
			.should(new ArchCondition<JavaMethod>("listen to a record that isn't a document or a JPA entity") {
				@Override
				public void check(JavaMethod listener, ConditionEvents events) {
					JavaClass event = eventOf(listener);
					if (event == null) {
						return;
					}
					if (!event.isAssignableTo(Record.class)) {
						events.add(violated(listener, listener.getFullName() + " listens to " + event.getName()
								+ ", which isn't a record"));
					}
					else if (event.isAnnotatedWith(DOCUMENT)) {
						events.add(violated(listener, listener.getFullName() + " listens to " + event.getName()
								+ ", which is a document"));
					}
					else if (event.isAnnotatedWith(JPA_ENTITY)) {
						events.add(violated(listener, listener.getFullName() + " listens to " + event.getName()
								+ ", which is a JPA entity"));
					}
				}
			})
			.because("an event is an immutable record that its business component publishes; persistent "
					+ "objects never travel")
			.allowEmptyShould(true);
	}

	static ArchRule onlyTheOwningComponentCreatesItsEvents(String base) {
		return classes()
			.should(new ArchCondition<JavaClass>("create only their own business component's events") {

				private final Set<String> heard = new HashSet<>();

				@Override
				public void init(Collection<JavaClass> allClasses) {
					this.heard.clear();
					for (JavaClass type : allClasses) {
						for (JavaMethod method : type.getMethods()) {
							JavaClass event = areListeners().test(method) ? eventOf(method) : null;
							if (event != null) {
								this.heard.add(event.getName());
							}
						}
					}
				}

				@Override
				public void check(JavaClass type, ConditionEvents events) {
					for (JavaConstructorCall call : type.getConstructorCallsFromSelf()) {
						JavaClass event = call.getTargetOwner();
						if (this.heard.contains(event.getName())
								&& !componentOf(event, base).equals(componentOf(type, base))) {
							events.add(violated(call, call.getOrigin().getFullName() + " creates " + event.getName()
									+ ", an event of " + owner(event, base)));
						}
					}
				}
			})
			.because("only the business component that owns an event publishes it; to make another "
					+ "component act, call its control")
			.allowEmptyShould(true);
	}

	static ArchRule wicketComponentsHoldNoPersistentObjects() {
		return noFields()
			.that().areDeclaredInClassesThat().areAssignableTo(Component.class)
			.and().areNotStatic()
			.should().haveRawType(DescribedPredicate.describe(
					"a document, a JPA entity or a record that isn't Serializable",
					(type) -> type.isAnnotatedWith(DOCUMENT) || type.isAnnotatedWith(JPA_ENTITY)
							|| (type.isAssignableTo(Record.class) && !type.isAssignableTo(Serializable.class))))
			.because("Wicket stores components serialised between requests; keep an id or a "
					+ "LoadableDetachableModel, and map persistent objects to a small Serializable record")
			.allowEmptyShould(true);
	}

	static ArchRule wicketComponentsAreNotSpringBeans() {
		return classes()
			.that().areAssignableTo(Component.class)
			.should(new ArchCondition<JavaClass>("carry no Spring annotations") {
				@Override
				public void check(JavaClass component, ConditionEvents events) {
					for (String annotation : SPRING_BEAN_ANNOTATIONS) {
						if (carries(component, annotation)) {
							events.add(violated(component, component.getName() + " is annotated with @"
									+ simpleName(annotation)));
						}
						for (JavaMethod method : component.getMethods()) {
							if (carries(method, annotation)) {
								events.add(violated(method, method.getFullName() + " is annotated with @"
										+ simpleName(annotation)));
							}
						}
					}
				}
			})
			.because("Wicket creates components itself, so Spring never proxies them; inject the boundary's "
					+ "facade with @SpringBean and put transactions, events and async work on it")
			.allowEmptyShould(true);
	}

	// the public methods of the Spring beans in a boundary that aren't Wicket components or entry points
	// the framework calls: listeners, schedules, tools, web endpoints and overridden methods
	private static DescribedPredicate<JavaMethod> areFacadeOperations(String base) {
		return DescribedPredicate.describe("are public methods of a boundary's facade", (method) -> {
			JavaClass owner = method.getOwner();
			if (!layerOf(owner, base).equals(BOUNDARY) || owner.isAssignableTo(Component.class)
					|| !carries(owner, "org.springframework.stereotype.Component")
					|| carries(owner, "org.springframework.stereotype.Controller")
					|| !method.getModifiers().contains(JavaModifier.PUBLIC)
					|| method.getModifiers().contains(JavaModifier.STATIC)
					|| method.getModifiers().contains(JavaModifier.SYNTHETIC)
					|| method.getModifiers().contains(JavaModifier.BRIDGE)) {
				return false;
			}
			boolean entryPoint = method.getAnnotations().stream().anyMatch((annotation) -> {
				String name = annotation.getRawType().getSimpleName();
				return name.endsWith("Listener") || name.endsWith("Mapping") || name.endsWith("Handler")
						|| ENTRY_POINTS.contains(name);
			});
			return !entryPoint && !overrides(method);
		});
	}

	private static final Set<String> ENTRY_POINTS = Set.of("Scheduled", "Bean", "Tool", "McpTool", "McpResource",
			"McpPrompt", "McpComplete", "MessageMapping", "SubscribeMapping");

	private static boolean overrides(JavaMethod method) {
		String[] parameters = method.getRawParameterTypes().stream().map(JavaClass::getName).toArray(String[]::new);
		JavaClass owner = method.getOwner();
		return owner.getAllRawInterfaces().stream()
			.anyMatch((type) -> type.tryGetMethod(method.getName(), parameters).isPresent())
				|| owner.getAllRawSuperclasses().stream()
					.anyMatch((type) -> type.tryGetMethod(method.getName(), parameters).isPresent());
	}

	private static DescribedPredicate<JavaClass> areInAComponentsBasePackage(String base) {
		return DescribedPredicate.describe("are in a business component's base package",
				(type) -> segments(type, base).length == 1);
	}

	private static DescribedPredicate<JavaClass> areInALayer(String base, String... layers) {
		List<String> wanted = Arrays.asList(layers);
		return DescribedPredicate.describe("are in a business component's " + String.join(" or ", layers),
				(type) -> wanted.contains(layerOf(type, base)));
	}

	private static DescribedPredicate<JavaMethod> areListeners() {
		return DescribedPredicate.describe("are annotated with @ApplicationModuleListener",
				(method) -> carries(method, LISTENER));
	}

	private static JavaClass eventOf(JavaMethod listener) {
		List<JavaClass> parameters = listener.getRawParameterTypes();
		return parameters.isEmpty() ? null : parameters.get(0);
	}

	// the package segments below the application's package; none for the root package and outside it
	private static String[] segments(JavaClass type, String base) {
		String packageName = type.getPackageName();
		if (!packageName.startsWith(base + ".")) {
			return new String[0];
		}
		return packageName.substring(base.length() + 1).split("\\.");
	}

	private static String componentOf(JavaClass type, String base) {
		String[] segments = segments(type, base);
		return (segments.length == 0) ? "" : segments[0];
	}

	private static String layerOf(JavaClass type, String base) {
		String[] segments = segments(type, base);
		return (segments.length > 1 && LAYERS.contains(segments[1])) ? segments[1] : "";
	}

	private static String owner(JavaClass event, String base) {
		String component = componentOf(event, base);
		return component.isEmpty() ? "the root package" : component;
	}

	private static boolean carries(CanBeAnnotated element, String annotation) {
		return element.isAnnotatedWith(annotation) || element.isMetaAnnotatedWith(annotation);
	}

	private static String simpleName(String annotation) {
		return annotation.substring(annotation.lastIndexOf('.') + 1);
	}
}
