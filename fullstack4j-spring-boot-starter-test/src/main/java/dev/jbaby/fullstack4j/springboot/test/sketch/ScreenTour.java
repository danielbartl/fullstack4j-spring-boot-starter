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
package dev.jbaby.fullstack4j.springboot.test.sketch;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;
import java.util.function.Consumer;

import com.microsoft.playwright.Browser;
import com.microsoft.playwright.BrowserContext;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.Playwright;
import com.microsoft.playwright.Response;
import com.microsoft.playwright.options.LoadState;
import com.microsoft.playwright.options.ScreenshotAnimations;
import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.domain.JavaModifier;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import org.apache.wicket.ThreadContext;
import org.apache.wicket.core.request.handler.BookmarkablePageRequestHandler;
import org.apache.wicket.core.request.handler.IPageClassRequestHandler;
import org.apache.wicket.core.request.handler.PageProvider;
import org.apache.wicket.markup.html.WebPage;
import org.apache.wicket.mock.MockWebRequest;
import org.apache.wicket.protocol.http.WebApplication;
import org.apache.wicket.request.IRequestHandler;
import org.apache.wicket.request.IRequestHandlerDelegate;
import org.apache.wicket.request.Url;

import org.springframework.web.context.WebApplicationContext;
import org.springframework.web.context.support.WebApplicationContextUtils;

import dev.jbaby.fullstack4j.springboot.test.docs.SystemDocument;

/**
 * Takes the screenshots of the system document: every page mounted at a path without parameters,
 * as a visitor and as each of the {@link Personas}, plus the stops you add, such as a page with an
 * id or a form showing its errors. Needs the screenshot add-on ({@code com.microsoft.playwright:playwright})
 * and the {@link SketchToolbar}, which signs the browser in. Run it from a test that starts the
 * application on a port, only when the document is built:
 * <pre class="code">
 * &#064;SpringBootTest(webEnvironment = RANDOM_PORT)
 * &#064;Import({SampleData.class, SketchToolbar.class})
 * &#064;EnabledIfSystemProperty(named = "fullstack4j.docs", matches = ".*")
 * class ScreenTourTests {
 *
 *     &#064;Test
 *     void takesTheScreenshots(&#064;LocalServerPort int port, &#064;Autowired WebApplication application,
 *             &#064;Autowired Personas personas) {
 *         ScreenTour.of(application, "http://localhost:" + port)
 *             .personas(personas)
 *             .stop("Resident", "/tickets/1", "A ticket")
 *             .stop("Resident", "/tickets/new", "A ticket without its details",
 *                     (page) -&gt; page.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions()
 *                         .setName("Report Problem")).click())
 *             .take();
 *     }
 * }
 * </pre>
 * <p>
 * A page that refuses the persona, or sends them elsewhere (to sign in, say), gets no screenshot; the
 * document lists who may open what. The tour fails when a page answers with a server error, or when a
 * stop you added gives no screenshot. Screenshots go to
 * {@code target/fullstack4j-docs/screens/}, under the sample data that ran
 * ({@code fullstack4j.sample-data}). Run the tour again with other sample data, such as
 * {@code empty}, from a second test class with that property, to show the blank slates.
 * </p>
 *
 * @author Daniel Bartl
 */
public final class ScreenTour {

	/** The persona of a visitor, who isn't signed in. */
	public static final String VISITOR = "Visitor";

	private final WebApplication application;

	private final String baseUrl;

	private final List<Personas.Persona> personas = new ArrayList<>();

	private final List<Stop> stops = new ArrayList<>();

	private String data = "full";

	private int width = 1280;

	private int height = 800;

	private ScreenTour(WebApplication application, String baseUrl) {
		this.application = Objects.requireNonNull(application, "application");
		this.baseUrl = baseUrl.endsWith("/") ? baseUrl.substring(0, baseUrl.length() - 1) : baseUrl;
		WebApplicationContext context = (application.getServletContext() != null)
				? WebApplicationContextUtils.getWebApplicationContext(application.getServletContext()) : null;
		if (context != null) {
			this.data = context.getEnvironment().getProperty(SketchToolbar.SAMPLE_DATA, "full");
		}
	}

	/**
	 * Starts a tour of the application running at {@code baseUrl}.
	 * @param application the application's Wicket application, whose package holds its pages
	 * @param baseUrl where the application runs, such as {@code http://localhost:54321}
	 * @return a tour of every page without parameters, as a visitor
	 */
	public static ScreenTour of(WebApplication application, String baseUrl) {
		return new ScreenTour(application, baseUrl);
	}

	/**
	 * Visits every page as each of the personas too.
	 * @param personas the sample data's personas
	 * @return this tour
	 */
	public ScreenTour personas(Personas personas) {
		this.personas.addAll(personas.all());
		return this;
	}

	/**
	 * Names the sample data the application runs with, when it isn't its
	 * {@code fullstack4j.sample-data} property: {@code full} unless set.
	 * @param data the sample data, such as {@code empty}
	 * @return this tour
	 */
	public ScreenTour sampleData(String data) {
		this.data = data;
		return this;
	}

	/**
	 * Sets the browser window's size; the screenshots show the whole page.
	 * @param width the width in CSS pixels
	 * @param height the height in CSS pixels
	 * @return this tour
	 */
	public ScreenTour window(int width, int height) {
		this.width = width;
		this.height = height;
		return this;
	}

	/**
	 * Adds a page the tour can't find on its own, such as one with an id.
	 * @param persona the label of the persona who opens it, or {@link #VISITOR}
	 * @param path the page's path, such as {@code /tickets/1}
	 * @param caption what the screenshot shows
	 * @return this tour
	 */
	public ScreenTour stop(String persona, String path, String caption) {
		return stop(persona, path, caption, (page) -> {
		});
	}

	/**
	 * Adds a page in a state reached by acting on it, such as a form showing its errors.
	 * @param persona the label of the persona who opens it, or {@link #VISITOR}
	 * @param path the page's path
	 * @param caption what the screenshot shows
	 * @param action what to do on the page before the screenshot, located by role and name
	 * @return this tour
	 */
	public ScreenTour stop(String persona, String path, String caption, Consumer<Page> action) {
		this.stops.add(new Stop(persona, path, caption, action));
		return this;
	}

	/**
	 * Visits the pages, takes the screenshots and adds them to the system document's list.
	 * @return what the tour saw, one line per visit
	 * @throws AssertionError if a page answered with a server error, or a stop gave no screenshot
	 */
	public List<Screen> take() {
		Map<String, String> pages = mountedPages();
		List<Screen> screens = new ArrayList<>();
		Path directory = SystemDocument.DIRECTORY.resolve(SystemDocument.SCREENS).resolve(name(this.data));
		try (Playwright playwright = Playwright.create();
				Browser browser = playwright.chromium().launch();
				BrowserContext context = browser.newContext(
						new Browser.NewContextOptions().setViewportSize(this.width, this.height));
				Page page = context.newPage()) {
			Files.createDirectories(directory);
			List<String> labels = new ArrayList<>(List.of(VISITOR));
			this.personas.forEach((persona) -> labels.add(persona.label()));
			for (String persona : labels) {
				signIn(page, persona);
				for (Map.Entry<String, String> mounted : pages.entrySet()) {
					screens.add(visit(page, directory, persona, mounted.getKey(), mounted.getValue(), null,
							(none) -> {
							}));
				}
			}
			for (Stop stop : this.stops) {
				signIn(page, stop.persona());
				screens.add(visit(page, directory, stop.persona(), stop.path(), pageOf(stop.path()),
						stop.caption(), stop.action()));
			}
		}
		catch (IOException ex) {
			throw new UncheckedIOException(ex);
		}
		record(screens);
		requireScreens(screens);
		return screens;
	}

	static void requireScreens(List<Screen> screens) {
		List<String> missing = screens.stream()
			.filter((screen) -> screen.file() == null)
			.filter((screen) -> screen.caption() != null || screen.outcome().matches("5\\d\\d"))
			.map((screen) -> screen.persona() + " on " + screen.path()
					+ ((screen.caption() != null) ? " (" + screen.caption() + ")" : "") + ": " + screen.outcome())
			.toList();
		if (!missing.isEmpty()) {
			throw new AssertionError("The screenshot tour, with " + screens.get(0).data()
					+ " sample data, got no screenshot of:\n  " + String.join("\n  ", missing));
		}
	}

	private void signIn(Page page, String persona) {
		if (this.personas.isEmpty() && VISITOR.equals(persona)) {
			// an application without personas, and perhaps without Spring Security: nobody to sign in
			return;
		}
		int index = -1;
		for (int i = 0; i < this.personas.size(); i++) {
			if (this.personas.get(i).label().equals(persona)) {
				index = i;
			}
		}
		if (index < 0 && !VISITOR.equals(persona)) {
			throw new IllegalArgumentException("No persona " + persona + "; the personas are " + this.personas);
		}
		page.navigate(this.baseUrl + SketchToolbar.SIGN_IN_AS + index);
	}

	private Screen visit(Page page, Path directory, String persona, String path, String pageClass, String caption,
			Consumer<Page> action) throws IOException {
		Response response = page.navigate(this.baseUrl + path);
		int status = (response != null) ? response.status() : 0;
		String redirect = redirect(path, page.url());
		if (status == 200 && redirect != null) {
			return new Screen(this.data, persona, path, pageClass, caption, "redirected to " + redirect, null, null);
		}
		if (status != 200) {
			return new Screen(this.data, persona, path, pageClass, caption, String.valueOf(status), null, null);
		}
		action.accept(page);
		page.waitForLoadState(LoadState.NETWORKIDLE);
		String file = name(persona) + slug(path) + ((caption != null) ? slug(caption) : "")
				+ ".png";
		// animations run to their end first, so a toast or a dialog shows as people see it
		page.screenshot(new Page.ScreenshotOptions().setPath(directory.resolve(file))
			.setFullPage(true)
			.setAnimations(ScreenshotAnimations.DISABLED));
		return new Screen(this.data, persona, path, pageClass, caption, "200", name(this.data) + "/" + file,
				page.title());
	}

	/** The path a visit to {@code path} was sent to instead, or null if it stayed; queries don't count. */
	static String redirect(String path, String url) {
		// without a session cookie yet, the servlet container keeps the session in the path
		String landed = URI.create(url).getPath().replaceFirst(";jsessionid=[^/]*$", "");
		return landed.equals(path.replaceFirst("\\?.*$", "")) ? null : landed;
	}

	private Map<String, String> mountedPages() {
		List<Class<? extends WebPage>> types = new ArrayList<>();
		for (JavaClass type : new ClassFileImporter().withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS)
			.importPackages(this.application.getClass().getPackageName())) {
			if (type.isAssignableTo(WebPage.class) && !type.getModifiers().contains(JavaModifier.ABSTRACT)) {
				types.add(type.reflect().asSubclass(WebPage.class));
			}
		}
		return pages(types);
	}

	/** Those of the pages mounted at a path without parameters, by path, found by asking Wicket for their URLs. */
	Map<String, String> pages(List<Class<? extends WebPage>> types) {
		Map<String, String> pages = new TreeMap<>();
		ThreadContext.setApplication(this.application);
		try {
			for (Class<? extends WebPage> pageClass : types) {
				if (isErrorPage(pageClass)) {
					continue;
				}
				Url url = this.application.getRootRequestMapper()
					.mapHandler(new BookmarkablePageRequestHandler(new PageProvider(pageClass)));
				if (url == null) {
					continue;
				}
				List<String> segments = url.getSegments();
				if (segments.isEmpty() || (segments.size() == 1 && segments.get(0).isEmpty())) {
					pages.putIfAbsent("/", pageClass.getName());
				}
				else if (!segments.get(0).equals("wicket")) {
					pages.putIfAbsent("/" + String.join("/", segments), pageClass.getName());
				}
			}
		}
		finally {
			ThreadContext.detach();
		}
		return pages;
	}

	// shown when something fails, with the status of the failure, so it is no screen to visit
	private static boolean isErrorPage(Class<? extends WebPage> pageClass) {
		try {
			return pageClass.getMethod("isErrorPage").getDeclaringClass() != org.apache.wicket.Page.class;
		}
		catch (NoSuchMethodException ex) {
			throw new IllegalStateException(ex);
		}
	}

	/** The class of the page Wicket shows at a path, for a stop's component, or null if it shows none. */
	String pageOf(String path) {
		ThreadContext.setApplication(this.application);
		try {
			MockWebRequest request = new MockWebRequest(Url.parse(path.substring(1)));
			IRequestHandler handler = this.application.getRootRequestMapper().mapRequest(request);
			while (handler instanceof IRequestHandlerDelegate delegate) {
				handler = delegate.getDelegateHandler();
			}
			return (handler instanceof IPageClassRequestHandler page) ? page.getPageClass().getName() : null;
		}
		finally {
			ThreadContext.detach();
		}
	}

	private static void record(List<Screen> screens) {
		Path list = SystemDocument.DIRECTORY.resolve(SystemDocument.SCREENS_LIST);
		List<String> lines = screens.stream().map(Screen::line).toList();
		try {
			Files.createDirectories(list.getParent());
			Files.write(list, lines, StandardOpenOption.CREATE, StandardOpenOption.APPEND);
		}
		catch (IOException ex) {
			throw new UncheckedIOException(ex);
		}
	}

	// a file or directory name: visitor, full
	static String name(String text) {
		return slug(text).substring(1);
	}

	// a part of a file name, after a hyphen: -orders-new, -home for the root
	static String slug(String text) {
		String slug = text.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", "-").replaceAll("-+$", "");
		return slug.isEmpty() || slug.equals("-") ? "-home" : (slug.startsWith("-") ? slug : "-" + slug);
	}

	private record Stop(String persona, String path, String caption, Consumer<Page> action) {
	}

	/**
	 * What the tour saw on one visit.
	 *
	 * @param data the sample data the application ran with
	 * @param persona who visited
	 * @param path the page's path
	 * @param pageClass the page's class, if known
	 * @param caption what the screenshot shows, for a stop
	 * @param outcome {@code 200}, another status, or where the page sent the persona
	 * @param file the screenshot, relative to the screens directory, if one was taken
	 * @param title the page's title, if a screenshot was taken
	 */
	public record Screen(String data, String persona, String path, String pageClass, String caption, String outcome,
			String file, String title) {

		String line() {
			return String.join("\t", this.data, this.persona, this.path, Objects.toString(this.pageClass, ""),
					Objects.toString(this.caption, ""), this.outcome, Objects.toString(this.file, ""),
					Objects.toString(this.title, "").replace('\t', ' '));
		}

		/**
		 * Reads a line {@link ScreenTour} wrote.
		 * @param line the line
		 * @return the visit
		 */
		public static Screen parse(String line) {
			String[] parts = line.split("\t", -1);
			return new Screen(parts[0], parts[1], parts[2], blank(parts[3]), blank(parts[4]), parts[5],
					blank(parts[6]), blank(parts[7]));
		}

		private static String blank(String text) {
			return text.isEmpty() ? null : text;
		}

	}

}
