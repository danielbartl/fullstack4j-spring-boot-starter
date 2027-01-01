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
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

import javax.tools.ToolProvider;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * The data diagram of the small shop under {@code src/test/resources/system-document}, whose
 * components each test gives the entities it is about. They are compiled, as the document reads the
 * classes and not their source.
 *
 * @author Daniel Bartl
 */
class DataDiagramTest {

	private static final String JPA = "import jakarta.persistence.*;\nimport java.util.*;\nimport java.time.*;\n";

	private static final String MONGO = "import org.springframework.data.annotation.*;\n"
			+ "import org.springframework.data.mongodb.core.mapping.*;\nimport java.util.*;\nimport java.time.*;\n";

	@TempDir
	Path project;

	@TempDir
	Path classes;

	private final List<String> sources = new ArrayList<>();

	@BeforeEach
	void copyTheShop() throws IOException {
		Path shop = Path.of("src/test/resources/system-document");
		try (Stream<Path> files = Files.walk(shop)) {
			for (Path file : files.filter(Files::isRegularFile).toList()) {
				Path target = this.project.resolve(shop.relativize(file).toString());
				Files.createDirectories(target.getParent());
				Files.copy(file, target);
			}
		}
	}

	@Test
	void givenJpaEntitiesThatHoldEachOther_whenTheDocumentIsWritten_thenTheirPageShowsHowManyBelongToWhat()
			throws Exception {
		// given
		entity("ordering", "OrderEntity", JPA, """
				@Entity public class OrderEntity {
					static final int MOST = 9;
					@Id @GeneratedValue Long id;
					String customerName;
					@Enumerated OrderStatus status;
					LocalDate dueOn;
					@Version long version;
					@Transient String hint;
					@OneToMany List<LineEntity> lines;
					@ManyToOne ShelfEntity pickedFrom;
				}
				""");
		entity("ordering", "LineEntity", JPA, "@Entity public class LineEntity { @Id Long id; int quantity; }");
		entity("ordering", "ShelfEntity", JPA, "@Entity public class ShelfEntity { @Id String code; }");
		entity("ordering", "OrderStatus", "", "public enum OrderStatus { OPEN, ON_ITS_WAY }");

		// when
		String page = write("ordering");

		// then
		assertThat(page).contains("<h3 id=\"entities\">Entities</h3>",
				"<title>Order: many Line</title>", "<title>Order: one Shelf, as Picked from</title>",
				">1</text>", ">many</text>", ">Picked from</text>",
				"<th scope=\"row\">Order<br><code>OrderEntity</code></th>"
						+ "<td>Customer name (text), Status (Open, On its way), Due on (date)</td>"
						+ "<td>many Line<br>one Shelf, as Picked from</td>",
				"<td>Code (text)</td>");
		assertThat(page).doesNotContain("MOST", "Most", "Hint", "Version (");
	}

	@Test
	void givenAnEntityThatKeepsAnothersId_whenTheDocumentIsWritten_thenItLeadsToTheOtherComponent() throws Exception {
		// given the ids of an order and of nothing that exists
		entity("ordering", "Order", MONGO, "@Document public record Order(@Id String id, String customer) { }");
		entity("stock", "Parcel", MONGO,
				"@Document public record Parcel(@Id String id, String orderId, String carrierId, Long shelfId) { }");

		// when
		String page = write("stock");

		// then
		assertThat(page).contains("<title>Parcel: one Order, by its id</title>",
				"<td>Carrier id (text), Shelf id (number)</td>"
						+ "<td>one Order from <a href=\"ordering.html\">Ordering</a>, by its id</td>",
				"in Ordering</text>");
		assertThat(page("ordering")).contains("<h3 id=\"entities\">Entities</h3>").doesNotContain("Parcel");
	}

	@Test
	void givenAnIdOfAnotherType_whenTheDocumentIsWritten_thenItIsNotTakenForTheEntitys() throws Exception {
		// given an order id from elsewhere: ours are numbers
		entity("ordering", "Order", JPA, "@Entity public class Order { @Id Long id; }");
		entity("stock", "Parcel", JPA, "@Entity public class Parcel { @Id Long id; String orderId; }");

		// when
		String page = write("stock");

		// then
		assertThat(page).contains("<td>Order id (text)</td>").doesNotContain("one Order");
	}

	@Test
	void givenAnIdOfItsOwnType_whenTheDocumentIsWritten_thenTheTypeTellsTheEntity() throws Exception {
		// given
		entity("ordering", "OrderId", "", "public record OrderId(String value) { }");
		entity("ordering", "Order", MONGO, "@Document public record Order(@Id OrderId id, String customer) { }");
		entity("stock", "Parcel", MONGO + "import com.acme.shop.ordering.entity.OrderId;\n",
				"@Document public record Parcel(@Id String id, List<OrderId> contents) { }");

		// when
		String page = write("stock");

		// then
		assertThat(page).contains("<title>Parcel: many Order, as Contents, by their ids</title>");
	}

	@Test
	void givenADocumentWithNestedRecords_whenTheDocumentIsWritten_thenTheyArePartsOfIt() throws Exception {
		// given
		entity("ordering", "Order", MONGO, """
				@Document public record Order(@Id String id, List<Line> lines, Address shipTo, Set<String> tags) {
					public record Line(String product, int quantity) { }
					public record Address(String city) { }
				}
				""");

		// when
		String page = write("ordering");

		// then
		assertThat(page).contains("<title>Order: many Line</title>", "<title>Order: one Address, as Ship to</title>",
				"<td>Tags (list of text)</td>", "class=\"part\"", "<td>Product (text), Quantity (number)</td>",
				"Line<br><code>Order.Line</code>");
	}

	@Test
	void givenBothSidesOfARelation_whenTheDocumentIsWritten_thenOneLineIsDrawn() throws Exception {
		// given
		entity("ordering", "Order", JPA,
				"@Entity public class Order { @Id Long id; @OneToMany(mappedBy = \"order\") List<Line> lines; }");
		entity("ordering", "Line", JPA, "@Entity public class Line { @Id Long id; @ManyToOne Order order; }");

		// when
		String page = write("ordering");

		// then
		assertThat(page).contains("<title>Line: one Order</title>", "<td>many Line</td>", "<td>one Order</td>")
			.doesNotContain("<title>Order: many Line</title>");
	}

	@Test
	void givenAProfileKeyedByItsUser_whenTheDocumentIsWritten_thenThereIsOnePerUser() throws Exception {
		// given
		entity("ordering", "UserEntity", JPA, "@Entity public class UserEntity { @Id Long id; String name; }");
		entity("stock", "ProfileEntity", JPA, "@Entity public class ProfileEntity { @Id Long userId; String mobile; }");

		// when
		String page = write("stock");

		// then
		assertThat(page).contains("<title>Profile: one User, by its id</title>").doesNotContain(">many</text>");
	}

	@Test
	void givenInheritedFields_whenTheDocumentIsWritten_thenTheyAreShownAndAnEntityAboveIsAKind() throws Exception {
		// given annotations on a getter too, as in older applications
		entity("stock", "Audited", JPA, """
				@MappedSuperclass public abstract class Audited {
					Instant createdAt; String cached;
					@Transient public String getCached() { return cached; }
				}
				""");
		entity("stock", "Item", JPA, "@Entity public class Item extends Audited { @Id Long id; boolean sold; }");
		entity("stock", "Widget", JPA, "@Entity public class Widget extends Item { int teeth; }");

		// when
		String page = write("stock");

		// then
		assertThat(page).contains("<td>Sold (yes/no), Created at (date and time)</td>",
				"<td>Teeth (number)</td><td>a kind of Item</td>", "<title>Widget: a kind of Item</title>");
		assertThat(page).doesNotContain("Cached");
	}

	@Test
	void givenEntitiesInACircleAndOneThatPointsToItself_whenTheDocumentIsWritten_thenAllAreDrawn() throws Exception {
		// given
		entity("stock", "Shelf", JPA,
				"@Entity public class Shelf { @Id Long id; @ManyToOne Shelf above; @ManyToOne Keeper keeper; }");
		entity("stock", "Keeper", JPA, "@Entity public class Keeper { @Id Long id; @ManyToOne Shelf favourite; }");

		// when
		String page = write("stock");

		// then
		assertThat(page).contains("<title>Shelf: one Shelf, as Above</title>", "<title>Shelf: one Keeper</title>",
				"<title>Keeper: one Shelf, as Favourite</title>");
	}

	@Test
	void givenAnEntityWithManyFields_whenTheDocumentIsWritten_thenTheBoxIsCutAndTheTableIsNot() throws Exception {
		// given 15 fields
		StringBuilder fields = new StringBuilder();
		for (int i = 1; i <= 15; i++) {
			fields.append("String field").append(i).append(";");
		}
		entity("stock", "Item", JPA, "@Entity public class Item { @Id Long id; " + fields + " }");

		// when
		String page = write("stock");

		// then
		assertThat(page).contains(">and 4 more</text>", "Field15 (text)").doesNotContain(">Field12</text>");
	}

	@Test
	void givenNoEntities_whenTheDocumentIsWritten_thenThereIsNoDiagram() throws Exception {
		// given a record that is nobody's entity
		entity("stock", "Count", "", "public record Count(int widgets) { }");

		// when
		String page = write("stock");

		// then
		assertThat(page).doesNotContain("Entities</h3>", "class=\"diagram data\"");
		assertThat(page("billing")).doesNotContain("Entities</h3>");
	}

	private void entity(String component, String name, String imports, String source) throws IOException {
		Path file = this.project.resolve("src/main/java/com/acme/shop/" + component + "/entity/" + name + ".java");
		Files.createDirectories(file.getParent());
		Files.writeString(file, "package com.acme.shop." + component + ".entity;\n" + imports + source);
		this.sources.add(file.toString());
	}

	private String write(String component) throws IOException {
		List<String> arguments = new ArrayList<>(
				List.of("-d", this.classes.toString(), "-cp", System.getProperty("java.class.path"), "-proc:none"));
		arguments.addAll(this.sources);
		assertThat(ToolProvider.getSystemJavaCompiler().run(null, null, null, arguments.toArray(String[]::new)))
			.isZero();
		Thread thread = Thread.currentThread();
		ClassLoader before = thread.getContextClassLoader();
		try (URLClassLoader loader = new URLClassLoader(new URL[] { this.classes.toUri().toURL() }, before)) {
			thread.setContextClassLoader(loader);
			SystemDocument.of(this.project).write();
		}
		finally {
			thread.setContextClassLoader(before);
		}
		return page(component);
	}

	private String page(String component) throws IOException {
		return Files.readString(this.project.resolve(SystemDocument.DIRECTORY).resolve(component + ".html"));
	}

}
