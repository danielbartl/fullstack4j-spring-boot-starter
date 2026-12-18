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

import java.net.URI;
import java.util.List;

import dev.jbaby.fullstack4j.springboot.WicketMounts;
import org.apache.wicket.markup.head.CssHeaderItem;
import org.apache.wicket.markup.head.IHeaderResponse;
import org.apache.wicket.markup.head.OnDomReadyHeaderItem;
import org.apache.wicket.request.cycle.RequestCycle;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.core.env.Environment;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.web.servlet.function.RouterFunction;
import org.springframework.web.servlet.function.RouterFunctions;
import org.springframework.web.servlet.function.ServerResponse;

import dev.jbaby.fullstack4j.springboot.test.sample.SignedInAs;

/**
 * The sketch toolbar: a small bar on every page that signs in as one of the {@link Personas}, or as
 * a visitor, and shows which sample data runs ({@code fullstack4j.sample-data}, {@code full} unless
 * set). Import it where people click through the application, never into page tests:
 * <pre class="code">
 * SpringApplication.from(ShopApplication::main)
 *     .with(SampleData.class, SketchToolbar.class)
 *     .run(args);
 * </pre>
 * <p>
 * {@code GET /sketch/as/{n}} signs in as the n-th persona, {@code -1} as a visitor, and goes back to
 * the page given as {@code back}. The {@link ScreenTour} uses the same paths. Those paths are open
 * whatever the application's own security says. Without Spring Security, the toolbar only shows the
 * sample data.
 * </p>
 *
 * @author Daniel Bartl
 */
@TestConfiguration(proxyBeanMethods = false)
public class SketchToolbar {

	/** The property that says which sample data runs, such as {@code full} or {@code empty}. */
	public static final String SAMPLE_DATA = "fullstack4j.sample-data";

	/** Where the toolbar signs in; followed by the persona's index, {@code -1} for a visitor. */
	public static final String SIGN_IN_AS = "/sketch/as/";

	@Bean
	WicketMounts sketchToolbarOnEveryPage(ObjectProvider<Personas> personas, Environment environment) {
		return (application) -> application.getHeaderContributorListeners()
			.add((response) -> render(response, personas.getIfAvailable(Personas::new).all(),
					environment.getProperty(SAMPLE_DATA, "full")));
	}

	private static void render(IHeaderResponse response, List<Personas.Persona> personas, String data) {
		// an id of its own: the script below adds the bar only while nothing has the bar's id
		response.render(CssHeaderItem.forCSS(CSS, "fullstack4j-sketch-toolbar-style"));
		String current = currentUsername();
		StringBuilder links = new StringBuilder(link(-1, "Visitor", current == null));
		for (int index = 0; index < personas.size(); index++) {
			Personas.Persona persona = personas.get(index);
			links.append(link(index, persona.label(), persona.username().equals(current)));
		}
		response.render(OnDomReadyHeaderItem.forScript(SCRIPT.formatted(links, escape(data))));
	}

	private static String link(int index, String label, boolean current) {
		String path = RequestCycle.get().getUrlRenderer().renderContextRelativeUrl(SIGN_IN_AS + index);
		return "<a href=\"%s\"%s>%s</a>".formatted(path, current ? " aria-current=\"true\"" : "", escape(label));
	}

	private static String currentUsername() {
		try {
			Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
			if (authentication == null || !authentication.isAuthenticated()
					|| "anonymousUser".equals(authentication.getPrincipal())) {
				return null;
			}
			return (authentication.getPrincipal() instanceof UserDetails user) ? user.getUsername()
					: authentication.getName();
		}
		catch (NoClassDefFoundError withoutSpringSecurity) {
			return null;
		}
	}

	private static String escape(String text) {
		return text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("'", "&#39;")
			.replace("\"", "&quot;");
	}

	private static final String SCRIPT = """
			(function () {
			  if (document.getElementById('fullstack4j-sketch-toolbar')) return;
			  var bar = document.createElement('nav');
			  bar.id = 'fullstack4j-sketch-toolbar';
			  bar.setAttribute('aria-label', 'Sketch');
			  bar.innerHTML = '<strong>Sketch</strong><span>View as</span>%s<span>data: %s</span>';
			  bar.querySelectorAll('a').forEach(function (a) {
			    a.href = a.getAttribute('href') + '?back=' + encodeURIComponent(location.pathname + location.search);
			  });
			  document.body.appendChild(bar);
			})();
			""";

	private static final String CSS = """
			#fullstack4j-sketch-toolbar { position: fixed; right: 1rem; bottom: 1rem; z-index: 2147483000;
			  display: flex; gap: .5rem; align-items: center; padding: .35rem .75rem;
			  font: 12px/1.4 system-ui, sans-serif; color: #3b2300; background: #fff8c5;
			  border: 2px dashed #9a6700; border-radius: .75rem; box-shadow: 0 2px 8px rgb(0 0 0 / .15); }
			#fullstack4j-sketch-toolbar a { color: inherit; padding: .1rem .5rem; border-radius: 999px;
			  text-decoration: none; border: 1px solid transparent; }
			#fullstack4j-sketch-toolbar a:hover, #fullstack4j-sketch-toolbar a:focus-visible { border-color: #9a6700; }
			#fullstack4j-sketch-toolbar a[aria-current] { background: #9a6700; color: #fff; }
			#fullstack4j-sketch-toolbar span:last-child { padding-left: .5rem; border-left: 1px solid #9a6700; }
			@media print { #fullstack4j-sketch-toolbar { display: none; } }
			""";

	/**
	 * Signing in as a persona, with Spring Security.
	 */
	@Configuration(proxyBeanMethods = false)
	@ConditionalOnClass(name = "org.springframework.security.web.SecurityFilterChain")
	static class SignIn {

		/** The toolbar's paths are open, whatever the application's own security says. */
		@Bean
		@Order(Ordered.HIGHEST_PRECEDENCE)
		SecurityFilterChain sketchToolbarPaths(HttpSecurity http) throws Exception {
			return http.securityMatcher("/sketch/**")
				.authorizeHttpRequests((requests) -> requests.anyRequest().permitAll())
				.csrf((csrf) -> csrf.disable())
				.build();
		}

		@Bean
		RouterFunction<ServerResponse> sketchSignInAsPersona(ObjectProvider<UserDetailsService> users,
				ObjectProvider<Personas> personas) {
			return RouterFunctions.route().GET(SIGN_IN_AS + "{index}", (request) -> {
				int index = Integer.parseInt(request.pathVariable("index"));
				SecurityContext context = SecurityContextHolder.createEmptyContext();
				List<Personas.Persona> all = personas.getIfAvailable(Personas::new).all();
				if (index >= 0 && index < all.size()) {
					UserDetails user = users.getObject().loadUserByUsername(all.get(index).username());
					context = SignedInAs.contextOf(user);
				}
				request.session()
					.setAttribute(HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY, context);
				String back = request.param("back").filter((path) -> path.startsWith("/")).orElse("/");
				return ServerResponse.seeOther(URI.create(back)).build();
			}).build();
		}

	}

}
