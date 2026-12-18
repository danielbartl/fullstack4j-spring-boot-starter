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

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * The people the sketch toolbar and the screenshot tour sign in as: one sample user per actor of
 * the system brief, such as a resident, a staff member and an administrator. Sample data declares
 * the bean and adds each persona once it has created the user:
 * <pre class="code">
 * personas.add("Resident", "priya&#064;example.com");
 * </pre>
 *
 * @author Daniel Bartl
 */
public class Personas {

	private final List<Persona> personas = new CopyOnWriteArrayList<>();

	/**
	 * Adds a persona.
	 * @param label what the toolbar and the document call the actor, such as "Resident"
	 * @param username the name the sample user signs in with
	 * @return these personas
	 */
	public Personas add(String label, String username) {
		this.personas.add(new Persona(label, username));
		return this;
	}

	/**
	 * Returns the personas in the order they were added.
	 * @return the personas
	 */
	public List<Persona> all() {
		return List.copyOf(this.personas);
	}

	/**
	 * One actor, as a sample user.
	 *
	 * @param label what the toolbar and the document call the actor
	 * @param username the name the sample user signs in with
	 */
	public record Persona(String label, String username) {
	}

}
