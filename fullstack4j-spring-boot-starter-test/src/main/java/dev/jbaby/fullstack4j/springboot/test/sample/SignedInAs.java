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
package dev.jbaby.fullstack4j.springboot.test.sample;

import java.util.function.Supplier;

import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;

/**
 * Runs sample work signed in as one of the application's users, so that the facades' checks of
 * who may do what apply to sample data too:
 * <pre class="code">
 * var as = new SignedInAs(users);
 * var ticket = as.call("resident@example.com", () -&gt; tickets.reportTicket(...));
 * </pre>
 * <p>
 * The user is loaded from the application's {@link UserDetailsService}, so the principal is the
 * same as after a real sign-in. Needs Spring Security.
 * </p>
 *
 * @author Daniel Bartl
 */
public final class SignedInAs {

	private final UserDetailsService users;

	public SignedInAs(UserDetailsService users) {
		this.users = users;
	}

	/**
	 * Runs {@code work} signed in as {@code username} and returns what it returns.
	 * @param <T> what the work returns
	 * @param username the name the user signs in with
	 * @param work what to do as that user
	 * @return what the work returned
	 */
	public <T> T call(String username, Supplier<T> work) {
		SecurityContext previous = SecurityContextHolder.getContext();
		SecurityContextHolder.setContext(contextOf(this.users.loadUserByUsername(username)));
		try {
			return work.get();
		}
		finally {
			SecurityContextHolder.setContext(previous);
		}
	}

	/**
	 * Runs {@code work} signed in as {@code username}.
	 * @param username the name the user signs in with
	 * @param work what to do as that user
	 */
	public void run(String username, Runnable work) {
		call(username, () -> {
			work.run();
			return null;
		});
	}

	/**
	 * Returns a security context with the given user signed in.
	 * @param user the user
	 * @return a new context holding the user
	 */
	public static SecurityContext contextOf(UserDetails user) {
		SecurityContext context = SecurityContextHolder.createEmptyContext();
		context.setAuthentication(
				UsernamePasswordAuthenticationToken.authenticated(user, null, user.getAuthorities()));
		return context;
	}

}
