package com.example.demo;

import dev.jbaby.wicket.springboot.test.WicketTest;
import org.apache.wicket.util.tester.WicketTester;
import org.junit.jupiter.api.Test;

// no persistence add-on, no UI add-on: the application still starts and serves its home page
@WicketTest
class DemoApplicationTests {

	@Test
	void startsWithoutAnyAddOn(WicketTester tester) {
		tester.startPage(tester.getApplication().getHomePage());
		tester.assertRenderedPage(tester.getApplication().getHomePage());
	}
}
