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

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;

/**
 * A clock that sample data moves forward while it creates records, so they don't all happen at
 * once, and that follows the real time afterwards. Components read the time from a {@link Clock}
 * bean; sample data declares this one as the primary clock:
 * <pre class="code">
 * &#064;Bean
 * &#064;Primary
 * SampleClock sampleClock() {
 *     return new SampleClock();
 * }
 * </pre>
 * <p>
 * then calls {@link #startAt(Instant)}, {@link #advance(Duration)} between records, and
 * {@link #live()} when it is done.
 * </p>
 *
 * @author Daniel Bartl
 */
public class SampleClock extends Clock {

	private final ZoneId zone;

	private volatile Instant now = Instant.now();

	private volatile boolean live = true;

	public SampleClock() {
		this(ZoneId.systemDefault());
	}

	public SampleClock(ZoneId zone) {
		this.zone = zone;
	}

	/**
	 * Stops the clock at the given time, until {@link #live()}.
	 * @param instant the time the next sample record is created at
	 * @return this clock
	 */
	public SampleClock startAt(Instant instant) {
		this.now = instant;
		this.live = false;
		return this;
	}

	/**
	 * Moves the stopped clock forward.
	 * @param duration how long after the previous sample record the next one happens
	 * @return this clock
	 */
	public SampleClock advance(Duration duration) {
		this.now = this.now.plus(duration);
		return this;
	}

	/**
	 * Lets the clock follow the real time again.
	 * @return this clock
	 */
	public SampleClock live() {
		this.live = true;
		return this;
	}

	@Override
	public Instant instant() {
		return this.live ? Instant.now() : this.now;
	}

	@Override
	public ZoneId getZone() {
		return this.zone;
	}

	@Override
	public Clock withZone(ZoneId zone) {
		return new SampleClock(zone).startAt(this.now);
	}

}
