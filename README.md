# fullstack4j Spring Boot Starter

**[Project page](https://danielbartl.github.io/fullstack4j-spring-boot-starter/)**

One dependency for a [fullstack4j](https://fullstack4j.dev) application: **Apache Wicket** with the
[Wicket Spring Boot Starter](https://github.com/danielbartl/wicket-spring-boot-starter) and **Spring Modulith**,
at versions that work together on **Spring Boot 4.2**. Persistence and UI components are add-ons you pick:
**MongoDB** or **JPA**, [**Wicket Oat**](https://github.com/danielbartl/wicket-oat) or
[**Shadwick**](https://shadwick.dev), at versions fullstack4j pins. A test starter next to it brings `@WicketTest`
with [wicket-testkit](https://github.com/danielbartl/wicket-testkit), Spring Modulith's test support,
Testcontainers, a MongoDB or PostgreSQL that Spring Modulith can actually run on, and the rules that keep a
fullstack4j application in shape as it grows.

---

## Motivation

A fullstack4j application builds every feature as one **business component**: a Spring Modulith module in Adam
Bien's [boundary-control-entity](https://airails.dev) shape, holding its Wicket pages, its logic, its persistent
types and its events. Putting that stack together by hand takes about a dozen dependencies, a few
`dependencyManagement` entries and some settings, and several of those steps fail in ways that are hard to trace
back:

- **Add-ons can bring an older Wicket.** Wicket Oat and Shadwick are built against a Wicket release of their own.
  Without an override, `wicket-extensions` and friends resolve to whichever version Maven meets first: a mix of
  Wicket versions that nobody has tested together.
- **Spring Modulith needs more from MongoDB than Spring Boot's defaults give.** Its event publication registry
  stores UUIDs, which the MongoDB driver refuses to encode until a UUID representation is set. And it runs every
  `@ApplicationModuleListener` in a transaction, which MongoDB only supports on a replica set: a single node, which
  is what a plain Testcontainers MongoDB is, fails the first event.
- **The root package is a module, too.** Spring Modulith checks it, so a Wicket application that mounts every page
  itself has to see every component's pages, which then can't stay hidden.

These starters settle all of that once. They hold little of their own: a BOM, one default property, a way for each
component to mount its own pages, two test configurations, and the architecture rules every fullstack4j
application follows. Everything past that point is ordinary Wicket, Spring Modulith and Spring Data.

The [Wicket Spring Boot Starter](https://github.com/danielbartl/wicket-spring-boot-starter) stays what it is: the
smallest thing that runs Wicket on Spring Boot, for any application, Spring Security included. This starter is the
opinionated bundle on top of it, for the fullstack4j stack in particular.

---

## Dependency Configuration

Import the BOM, then add the starter, and the test starter in test scope, without a version (check
[Maven Central](https://central.sonatype.com/artifact/dev.jbaby/fullstack4j-spring-boot-starter) for the latest
release):

```xml
<dependencyManagement>
    <dependencies>
        <dependency>
            <groupId>dev.jbaby</groupId>
            <artifactId>fullstack4j-dependencies</artifactId>
            <version>0.8.2</version>
            <type>pom</type>
            <scope>import</scope>
        </dependency>
    </dependencies>
</dependencyManagement>

<dependencies>
    <dependency>
        <groupId>dev.jbaby</groupId>
        <artifactId>fullstack4j-spring-boot-starter</artifactId>
    </dependency>

    <dependency>
        <groupId>dev.jbaby</groupId>
        <artifactId>fullstack4j-spring-boot-starter-test</artifactId>
        <scope>test</scope>
    </dependency>
</dependencies>
```

Then add one persistence add-on and, if you like, one UI add-on, also without versions. The BOM pins Spring
Modulith, every Wicket module, the Wicket Spring Boot Starter, wicket-testkit, Taikai, Wicket Oat and Shadwick;
Spring Boot's parent pins the rest: the BOM leaves Spring Boot's own versions alone, so your application runs with
those of its Spring Boot release.

*Since 0.8.1.* The BOM of 0.8.0 replaced the versions of Spring Framework, Spring Security, Spring Data, Jackson and
others with those of Spring Boot 4.2.0. If you imported `spring-boot-dependencies` ahead of it for that reason, you can
drop that import. An application that doesn't inherit from `spring-boot-starter-parent` now has to have it.

### Add-ons

| Add-on | Add to `dependencies` | Add in test scope | Test configuration |
|---|---|---|---|
| **MongoDB** | `spring-boot-starter-data-mongodb`, `spring-modulith-starter-mongodb` | `org.testcontainers:testcontainers-mongodb` | [`MongoDbReplicaSetConfiguration`](#databases-in-tests-and-while-developing) |
| **JPA** | `spring-boot-starter-data-jpa`, `spring-modulith-starter-jpa`, a JDBC driver such as `org.postgresql:postgresql` | `org.testcontainers:testcontainers-postgresql` | [`PostgreSqlConfiguration`](#databases-in-tests-and-while-developing) |
| **Wicket Oat** | `dev.jbaby:wicket-oat-core` | | |
| **Shadwick** | `dev.jbaby:shadwick` | | |
| **Screenshots** | | `com.microsoft.playwright:playwright` | [`ScreenTour`](#the-system-document) |

The persistence add-on brings Spring Modulith's event publication registry, and with it
`@ApplicationModuleListener`. For MongoDB, the starter also sets [the UUID default](#the-uuid-default).
For Shadwick, it lets Spring Boot DevTools reload Shadwick with your pages after a restart.

For batch work, use Spring Batch, whose version Spring Boot manages. JobRunr isn't an add-on yet.

### What they bring

| Artifact | Brings |
|---|---|
| `fullstack4j-dependencies` | The versions above, for your `dependencyManagement` |
| `fullstack4j-spring-boot-starter` | `wicket-spring-boot-starter` (Wicket, `@SpringBean`, Spring MVC, embedded Tomcat, and the fit to Spring Security when you have it), `wicket-core` and `wicket-extensions`, `spring-modulith-starter-core`, and [`WicketMounts`](#each-component-mounts-its-pages) |
| `fullstack4j-spring-boot-starter-test` | `wicket-spring-boot-starter-test` (`WicketTester`, `@WicketTest`, Spring Boot's test starter), [wicket-testkit](https://github.com/danielbartl/wicket-testkit), `spring-modulith-starter-test` (ArchUnit included), `spring-boot-testcontainers`, `testcontainers-junit-jupiter`, [Taikai](https://github.com/enofex/taikai), [`MongoDbReplicaSetConfiguration`, `PostgreSqlConfiguration`](#databases-in-tests-and-while-developing), [`Fullstack4jRules`](#the-fullstack4j-rules), [Datafaker with a `Faker` bean, `SampleClock` and `SignedInAs`](#sample-data), the [sketch toolbar](#sketching-the-interface-first) and [the system document](#the-system-document) |

### Spring Security

Add `spring-boot-starter-security` and configure it as usual: the Wicket Spring Boot Starter exempts Wicket's own
calls from CSRF, isolates resources and hands a refused page back to Spring Security. In page tests, wrap the
tester with `WicketTestkit.of(tester).sameOrigin()`, so that forms pass Wicket's resource isolation.

### One Wicket version

The BOM manages every Wicket module at the Wicket version of the Wicket Spring Boot Starter, so Wicket Oat,
Shadwick or a WicketStuff library can't pull in another one. The [Compatibility Matrix](#compatibility-matrix)
lists it.

---

## Each Component Mounts Its Pages

*Since 0.8.0.* A component's boundary contributes its mounts as a `WicketMounts` bean, and the starter calls every
one once Wicket has initialised the application:

```java
@Component
class OrderMounts implements WicketMounts {

    @Override
    public void mount(WebApplication application) {
        application.mountPage("/orders", OrdersPage.class);
        application.mountPage("/orders/${id}", OrderPage.class);
    }
}
```

Your `WebApplication` then mounts nothing itself, and its package depends on no component's pages, which stay
hidden from the rest of the application. The home page is the one page it still names: expose that one with a
type-level `@NamedInterface`. Beans that carry `@Order` are called in that order.

---

## The UUID Default

With the MongoDB add-on, the starter sets

```properties
spring.mongodb.representation.uuid=standard
```

as a default with the lowest precedence of all property sources. A value of your own, in
`application.properties`, as the environment variable `SPRING_MONGODB_REPRESENTATION_UUID` or on the
command line, always wins over it. Without any value, publishing the first event fails with "The
uuidRepresentation has not been specified, so the UUID cannot be encoded".

---

## Databases in Tests and While Developing

`MongoDbReplicaSetConfiguration` starts `mongo:8.0` in Docker as a replica set, and `PostgreSqlConfiguration`
(*since 0.8.0*) starts `postgres:18`. Each connects the application through `@ServiceConnection`, and each needs its
Testcontainers module in test scope (see [Add-ons](#add-ons)). Import the one for your add-on into tests:

```java
@WicketTest
@Import(MongoDbReplicaSetConfiguration.class)
class OrdersPageTests {
    // ...
}
```

and into the application started from the test classpath while developing:

```java
public class TestShopApplication {

    public static void main(String[] args) {
        SpringApplication.from(ShopApplication::main)
            .with(MongoDbReplicaSetConfiguration.class)
            .run(args);
    }
}
```

```bash
./mvnw spring-boot:test-run      # http://localhost:8080, on a throwaway MongoDB
```

Docker has to be running. Spring caches test contexts, so all tests sharing a context share one
container. With JPA, replace `MongoDbReplicaSetConfiguration` with `PostgreSqlConfiguration`; the schema is yours,
created by Flyway or Liquibase as in production. `fullstack4j.test.postgresql.image` (or
`FULLSTACK4J_TEST_POSTGRESQL_IMAGE`) runs another PostgreSQL image.

### Another MongoDB image

*Since 0.4.0.* The container runs `mongo:8.0`, the MongoDB line most production databases run
(0.3.x and earlier run `mongo:8`, which follows MongoDB's newest 8.x release). To run another image,
set `fullstack4j.test.mongodb.image`, in `src/test/resources/application.properties` for the
project or as an environment variable for one machine:

```bash
export FULLSTACK4J_TEST_MONGODB_IMAGE=mongo:7.0
```

### MongoDB doesn't start: "Linux kernel versions 6.19 and newer has a known incompatibility"

Every test that needs MongoDB fails with `Container startup failed for image mongo:8.0`, and the
container's log says:

```
MongoDB cannot start: Linux kernel versions 6.19 and newer has a known incompatibility with this
version of MongoDB.
```

MongoDB 8 refuses to start on Linux kernels 6.19 to 7.0.13, which break the memory allocator it
uses ([SERVER-125742](https://jira.mongodb.org/browse/SERVER-125742)). The kernel that runs Docker
decides, so `uname -r` there tells you. Docker Desktop brings its own kernel.

- **Update the kernel** to 7.0.14 or later, which fixes the allocator. Nothing else changes.
- Until then, **run MongoDB 7.0** on that machine (starter 0.4.0 and later):
  `FULLSTACK4J_TEST_MONGODB_IMAGE=mongo:7.0`. It
  uses an older allocator and runs on those kernels; Spring Modulith's events work on it as well.
- **On GitHub Actions**, `ubuntu-latest` has such a kernel since image 20261018 (7.0.0). Use
  `runs-on: ubuntu-22.04` (kernel 6.8), or set the variable for the job.

Don't switch to MongoDB 9.0 or 8.2 for this: they use the same allocator without the check, so
they start, but can crash later.

### Moving from 0.7

0.8.0 makes MongoDB and Wicket Oat add-ons, moves to Java 25, Wicket 11 and Spring Boot 4.2, and replaces slices
with business components:

1. Build with JDK 25 or later and set `java.version` to 25.
2. Import `fullstack4j-dependencies` and drop the starters' versions.
3. Add the MongoDB and Wicket Oat add-ons from the table above; `testcontainers-mongodb` goes in test scope.
4. Move each slice's `internal` classes into `boundary`, `control` and `entity` (see
   [the rules](#the-fullstack4j-rules)), give each component's pages a `WicketMounts` bean, and expose what other
   components call with `@NamedInterface`. The [fullstack4j skill](https://github.com/danielbartl/fullstack4j-skill)
   walks through it.
5. Wicket Oat 0.8 replaced its light and dark `OatTheme` with `OatMode`.

---

## The fullstack4j Rules

*Since 0.3.0; business components since 0.8.0.* A fullstack4j application is built from business components (BCs)
in Adam Bien's boundary-control-entity pattern, as [airails' `bce` skill](https://airails.dev) states it, on Spring
Modulith. A BC is a direct subpackage of the application's package and a Spring Modulith module:

| Package | Holds |
|---|---|
| `<bc>` | Only `package-info.java`: the spec, and `@ApplicationModule` |
| `<bc>.boundary` | Where the outside reaches the component: pages, endpoints, listeners, schedules, the `WicketMounts` bean, and a facade with the transactions and the authorization |
| `<bc>.control` | The logic, without transactions; what other components call, exposed with `@NamedInterface` |
| `<bc>.entity` | Documents, JPA entities and repositories, with their behaviour, and the records and events other components see |

Spring Modulith's `ApplicationModules.verify()` keeps BCs free of cycles and to what each exposes.
`Fullstack4jRules` checks the BCE shape, with [Taikai](https://github.com/enofex/taikai) and ArchUnit. Run both:

```java
class ArchitectureTests {

    @Test
    void componentsUseOnlyWhatOthersExpose() {
        ApplicationModules.of(ShopApplication.class).verify();
    }

    @Test
    void followsTheFullstack4jRules() {
        Fullstack4jRules.builder(ShopApplication.class)
            .build()
            .checkAll();
    }
}
```

| Rule | Why |
|---|---|
| A BC is named after a business capability, as one lowercase word (not `shared`, `util` or `ordermanagement`), and holds only `boundary`, `control` and `entity`; its base package holds only the spec | One BC is one capability, from page to database |
| Within a BC, dependencies point from boundary to control to entity | The lower layers never know who calls them |
| Other BCs use a BC's control and entity, never its boundary; an entity uses only entities | The boundary is where the outside reaches a BC. The root package, which assembles the application, may use any BC |
| `@Transactional`, `@PreAuthorize` and the like, listeners and schedules live in the boundary | A request, an event or a schedule enters there; control and entity run inside its transaction |
| Documents, JPA entities and repositories live in `entity` | Other BCs get records and events |
| Wicket components live in a boundary and use no repositories, Spring Data, JPA or MongoDB driver | Data goes through the facade, which holds the transaction |
| An `@ApplicationModuleListener` listens to a record, never to a document or a JPA entity | Events are immutable records |
| Only the BC that owns an event creates it | A BC that wants another to act calls its control |
| Wicket components hold no documents, JPA entities or records that aren't `Serializable` | Wicket serialises components between requests. The rule also finds objects captured by anonymous components |
| Wicket components carry no Spring annotations such as `@Component`, `@Transactional`, `@Async` or `@EventListener` | Spring never proxies a component, so the annotations do nothing |
| No class is named `*Service`, `*Impl`, `*Manager`, `*Creator`, `*Control` or `*Dto` | A facade is named after what it holds (`Orders`), a record after what it is |
| No `@Autowired` fields, and no bean calls its own `@Transactional`, `@Async` or listener methods | Constructor injection; a call to itself bypasses Spring's proxy |
| Every public method of a boundary's facade has a caller in the application | A facade offers what its pages, listeners and tools use. An operation nobody calls lacks its page, or the spec promises something nobody asked for. Listeners, schedules, MCP tools, web endpoints and overridden methods are entry points and need no caller |
| Main code doesn't use Datafaker | Sample data belongs to tests, and Datafaker isn't shipped |
| No test is `@Disabled` | A switched-off test still names its requirement, so the spec would look tested |

A component whose boundary holds the layout every page extends, and the pieces pages share, is the one exception:
name it, and other BCs' boundaries may use its boundary.

```java
Fullstack4jRules.builder(ShopApplication.class, "shell")
```

Each violation names the class, the fullstack4j rules also say how to fix it, and `checkAll()` reports every
violation in one run. Test classes are left out, except from the rule on `@Disabled`. The rules pass on a project
that has no components yet, such as a freshly generated one, with or without either persistence add-on. Leave
Taikai's `failOnEmpty` off: on such a project, some of Taikai's own rules would fail with it.

The builder is an ordinary Taikai builder. Add rules of your own to it, or exclude classes from every rule:

```java
Fullstack4jRules.builder(ShopApplication.class)
    .excludeClasses("com.acme.shop.legacy..")
    .java(java -> java.noUsageOf(java.util.Date.class))
    .build()
    .checkAll();
```

## Sketching the Interface First

*Since 0.8.0.* Build the screens before the logic ([Getting Real](https://basecamp.com/gettingreal/09.1-interface-first)):
a sketch is real boundary code, the pages, their markup, the records they show and a facade with the methods the real
one will have, but keeping its records in memory. People click through it in Shadwick's hand-drawn skin before
anyone writes the logic; once the screens are right, the facade's body is replaced and the pages stay.

```java
// sketch: keeps the visits in memory until the component is applied
@Component
public class Visits {

    private final Map<Long, Visit> visits = new ConcurrentHashMap<>();

    public List<Visit> upcoming() { … }

    @PreAuthorize("hasRole('VET')")
    public Visit book(String patient, String reason) { … }
}
```

The skin is the application's choice: `Shadwick.install(this).setSkin(Skin.SKETCH)`, read from a property such as
`app.skin=sketch`. The rules hold from the first sketch: pages reach data only through the facade, and every facade
method needs a caller.

`SketchToolbar`, a test configuration, adds a small bar to every page: it shows which sample data runs, and signs in
as each persona with one click (Spring Security's `UserDetailsService` loads them). Import it with the sample data
into the application that `./mvnw spring-boot:test-run` starts, never into tests:

```java
public class TestApplication {

    public static void main(String[] args) {
        SpringApplication.from(ClinicApplication::main).with(SampleData.class, SketchToolbar.class).run(args);
    }
}
```

The application names its personas in a `Personas` bean, usually in its `SampleData`:
`personas.add("Vet", "vet@clinic.example")`.

## Sample Data

*Since 0.8.0.* The test starter brings [Datafaker](https://www.datafaker.net) and a `Faker` bean. It stays in
test code, so it never ships, and the rules fail if main code uses it.

| Property | Default | |
|---|---|---|
| `fullstack4j.faker.seed` | `42` | The same seed gives the same data, and the same screenshots, on every run |
| `fullstack4j.faker.locale` | `en` | The language of Datafaker's own words |

The bean also reads every `src/test/resources/faker/*.yml`, the application's own words, for the language of the
file's top-level key; English words also serve a Faker in another language:

```yaml
en:
  faker:
    clinic:
      reason: ["Vaccination", "Limping on the left paw", "Annual check-up"]
```

```java
faker.resolve("clinic.reason")
```

Sample data is created through the facades, as people would create it, by an `ApplicationRunner` in a test
configuration, with two helpers:

- `SignedInAs` runs a call as a user, so the facades' `@PreAuthorize` checks hold: `signedInAs.run("vet@clinic.example", () -> visits.book(…))`.
- `SampleClock`, a `Clock` to declare as `@Primary`, moves forward while the data is created (`startAt`, `advance`)
  and follows the real time afterwards (`live()`), so records get believable dates.

Tests that prove a requirement keep literal values; Datafaker is for the data around them.

## The System Document

*Since 0.8.0.* `./mvnw verify -Dfullstack4j.docs` writes a static site about the application to
`target/fullstack4j-docs`, for the people who decide what it does, those who build it and those who keep its
architecture. It is built from what the project already holds:

- the system brief and the capability briefs in `docs/briefs`;
- the root package's system doc, and each component's spec in its `package-info.java`;
- the tests of the run: a requirement is proved when a test whose display name starts with its id passes, in the
  component's package;
- Spring Modulith's model: which components use which, and their events;
- the compiled JPA entities and MongoDB documents: what each component keeps (since 0.8.2);
- the screenshots, when the application has the screenshot add-on.

| Page | Shows |
|---|---|
| `index.html` | The mission, the capabilities with their status (planned, sketched, no spec, specified, built), what is around them (such as the shared layout), who does what as a use case diagram (since 0.8.2), how the components depend on each other, the actors and the glossary |
| One per component | What it does (screens, requirements, each proved, failing or not tested), how it fits (uses, used by, events, and its entities as a data diagram, since 0.8.2), and for developers (operations, classes, the briefs) |
| `architecture.html` | The stack, interactions, invariants, decisions, a dependency matrix, who may open which page, and the rules |
| `gaps.html` | Planned capabilities, sketches without a spec, code without a spec, requirements without a passing test, the briefs' open issues |

A capability is *planned* until it has code. One that has only its place in the app map, a page saying what it will
show, stays planned when the `>` line of its `package-info.java` starts with `Planned:`; a sketch's starts with
`Sketch:`. A component that holds only a boundary exposed as `@NamedInterface("layout")`, the page layout the others
share, is marked *layout*: it needs no spec and is no gap.

The use case diagram takes who does a use case from the brief's step that names it, when the step begins with them:
``1. `list-all-tickets` — the administrator asks for every ticket``. Names stand in a use case only if they are not all
of the capability's actors.

The data diagram shows what the code states: associations, embedded parts and superclasses, and another entity's id.
An id is recognized by its own type, such as `OrderId`, or by its field's name: `orderId` is the id of `Order` or
`OrderEntity`, in the same or another component, when it has the type of that entity's id. A field named otherwise,
such as `createdBy`, stays a plain field, as nothing in the code says what it points to.

Before the implementation, the document shows each capability from its brief and its sketch's screenshots;
afterwards, it is a snapshot of the application. It needs nothing but the test starter: the listener that writes it
registers itself with JUnit and only runs when the property is set.

**Screenshots** are an add-on: add `com.microsoft.playwright:playwright` in test scope, whose version the BOM
manages, install its browser once (`mvn exec:java -e -Dexec.mainClass=com.microsoft.playwright.CLI
-Dexec.args="install chromium"`), and write one test that takes the tour:

```java
@SpringBootTest(webEnvironment = RANDOM_PORT)
@Import({ SampleData.class, SketchToolbar.class })
@EnabledIfSystemProperty(named = "fullstack4j.docs", matches = ".*")
class ScreenTourTests {

    @Test
    void givenTheSampleData_whenEveryPageIsVisited_thenEachPersonaHasItsScreenshots(
            @Autowired WebApplication application, @Autowired Personas personas, @LocalServerPort int port) {
        ScreenTour.of(application, "http://localhost:" + port)
            .personas(personas)
            .stop("Vet", "/visits/1", "A visit")
            .take();
    }
}
```

The tour signs in as a visitor and as each persona through the sketch toolbar's sign-in, visits every page mounted
without parameters and the stops you name, and records what each persona got, which the document shows as an
access matrix. A stop may also act on the page before the screenshot, to show a form with its errors, say. For the
blank slates, run a second tour class with `fullstack4j.sample-data=empty`.

A page that refuses a persona is part of that matrix. A page that answers with a server error, or a stop without a
screenshot, fails the test and is named in its message. Pages that are error pages themselves (`isErrorPage()`) are
left out.

---

## Compatibility Matrix

| Starter | Spring Boot | Spring Modulith | Apache Wicket | Wicket Spring Boot Starter | Wicket Oat | Shadwick | Taikai | Java |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| **`0.8.x`** (Current) | `4.2.x` | `2.2.x` | `11.1.x` | `0.4.x` | `0.8.x`, since 0.8.2 `0.9.x` (add-on) | `0.4.x` (add-on) | `3.1.x`, since 0.8.2 `3.2.x` | 25 or later |
| `0.7.x` | `4.1.x` | `2.1.x` | `10.11.x` | `0.3.x` | `0.6.x` | – | `2.0.x` | 17 to 25 |
| `0.6.x` | `4.1.x` | `2.1.x` | `10.11.x` | `0.2.x` | `0.6.x` | – | `2.0.x` | 17 to 25 |
| `0.5.x` | `4.1.x` | `2.1.x` | `10.11.x` | `0.2.x` | `0.5.x` | – | `2.0.x` | 17 to 25 |
| `0.4.x` | `4.1.x` | `2.1.x` | `10.11.x` | `0.2.x` | `0.4.x` | – | `2.0.x` | 17 to 25 |
| `0.3.x` | `4.1.x` | `2.1.x` | `10.11.x` | `0.2.x` | `0.4.x` | – | `2.0.x` | 17 to 25 |
| `0.2.x` | `4.1.x` | `2.1.x` | `10.11.x` | `0.2.x` | `0.4.x` | – | – | 17 to 25 |
| `0.1.x` | `4.1.x` | `2.1.x` | `10.11.x` | `0.2.x` | `0.3.x` | – | – | 17 to 25 |

Each Spring Modulith line belongs to one Spring Boot line (2.1 to Boot 4.1, 2.2 to Boot 4.2), so each starter
release supports one Spring Boot line.

0.8.0 needs Java 25 or later. A component's spec is Markdown Javadoc (`///`,
[JEP 467](https://openjdk.org/jeps/467)), and 25 is the first long-term support release that has it; on Java 21 it
would be an ordinary comment. An application on 0.8.0 builds and passes its tests, `@SpringBean` pages included, on
Java 25, 26 and 27. Wicket 10.11, in 0.7.x and earlier, couldn't create its `@SpringBean` proxies on Java 26 and later.

Compatibility is checked by the integration tests under `fullstack4j-spring-boot-starter-test/src/it`: projects
shaped like ones generated by Spring Initializr, inheriting from `spring-boot-starter-parent`, importing the BOM and
depending on nothing but the starters and their add-ons.

- `mongodb-and-oat` renders a page of Wicket Oat components with `@WicketTest`, sends an event from one business
  component to another through MongoDB, and mounts each component's pages.
- `jpa-and-shadwick` does the same on PostgreSQL with Shadwick.
- `fresh-project`, a freshly generated project without add-ons, has to start and pass the rules.
- `sketch` is a sketch on Shadwick without persistence: an in-memory facade, sample data from the `Faker` bean,
  the toolbar's sign-in, and the system document, written by `verify -Dfullstack4j.docs`.
- `rule-violations` breaks each rule once and has to fail with exactly those violations.
- `bom-without-spring-boot` imports the BOM without Spring Boot's parent and has to fail, because the BOM manages none
  of Spring Boot's versions.

All the others run `ApplicationModules.verify()` and the fullstack4j rules, and fail the build if two Wicket artifacts
resolve to different versions. To check another Spring Boot 4.2 patch release, run from the root:

```bash
mvn verify -Dspring-boot.version=4.2.1
```

---

## Development Console (optional)

[BootUI](https://www.julien-dubois.com/boot-ui/) is a local developer console for Spring Boot: health,
log tail, exceptions, HTTP exchanges, startup timing, beans and JVM views, plus a local MCP server
that lets a coding agent look into the running application. It is not part of the starters, because
it is a development tool, and Spring Boot's build plugin would package it into your production jar.
Its database panels are built for JDBC databases: they cover the JPA add-on, not MongoDB.

In a fullstack4j project it fits best in **test scope**: `spring-boot:test-run` starts the
application from the test classpath, so the console is there while you develop and can never reach
the jar you deploy.

```xml
<dependency>
    <groupId>com.julien-dubois.bootui</groupId>
    <artifactId>bootui-spring-boot-starter</artifactId>
    <version>2.1.0</version>
    <scope>test</scope>
</dependency>
```

BootUI switches itself on in the `dev` and `local` profiles, so activate one in `TestShopApplication`:

```java
SpringApplication.from(ShopApplication::main)
    .with(MongoDbReplicaSetConfiguration.class)
    .withAdditionalProfiles("dev")
    .run(args);
```

`./mvnw spring-boot:test-run` then serves the console at http://localhost:8080/bootui, next to your
Wicket pages: Wicket passes the requests it doesn't handle on to Spring MVC, where BootUI lives. Your
tests stay unaffected, since they run without the `dev` profile. BootUI also switches itself on
whenever `spring-boot-devtools` is on the classpath; if you add DevTools, set
`bootui.enabled=false` for your tests.

---

## What Is Not Included

- **Docker Compose.** fullstack4j starts its development database with Testcontainers instead. A
  starter can't ship the `compose.yaml` your project would need, Spring Boot's generated one starts a
  single MongoDB node, and `spring-boot-docker-compose` is meant to be an optional, development-only
  dependency of your own.
- **Spring Boot DevTools**, for the same reason. It works with the Wicket starter and with Shadwick out of the
  box if you add it.
- **Spec traceability tests.** The [fullstack4j skill](https://github.com/danielbartl/fullstack4j-skill)
  ships `SpecTraceabilityTests`, which matches the requirements in each component's spec to their tests.
  The spec format belongs to the skill, so the test does too.

---

## Building and Releasing

`mvn verify` builds the BOM and both starters, runs their tests and the integration tests. Build with JDK 25 or
26, with Docker running for the MongoDB and PostgreSQL tests. On JDK 27 the starters build, but the Groovy that checks
the `rule-violations` integration test can't read Java 27 class files yet.

Releases go to Maven Central through the Central Portal, from the Release workflow. Pushing a tag
releases the version it names, while `main` stays on the next `-SNAPSHOT`:

1. Update the version in the README's dependency snippets and compatibility matrix, and in the
   project page (`docs/index.html`), then commit.
2. Tag and push:
   ```bash
   git tag vX.Y.Z
   git push origin vX.Y.Z
   ```
3. Once the release is on Maven Central, move `main` to the next development version:
   ```bash
   mvn versions:set -DnewVersion=X.Y+1.0-SNAPSHOT -DgenerateBackupPoms=false
   ```

The workflow runs the full build, attaches sources and Javadoc, signs everything with GPG, uploads it
and creates a GitHub Release. It needs the repository secrets `MAVEN_CENTRAL_USERNAME` and
`MAVEN_CENTRAL_PASSWORD` (a Central Portal user token), and `GPG_PRIVATE_KEY` and `GPG_PASSPHRASE`. To
review a release in the Central Portal before it goes public, set the repository variable
`CENTRAL_AUTO_PUBLISH` to `false`.

When the Wicket Spring Boot Starter moves to a new Wicket version, move `wicket.version` in the parent
pom with it: Dependabot leaves Wicket alone for that reason.

---

Apache Wicket, Wicket and Apache are trademarks of The Apache Software Foundation. This project is
not affiliated with or endorsed by the ASF.
