package com.example.clinic;

import dev.jbaby.shadwick.Shadwick;
import dev.jbaby.shadwick.Skin;
import org.apache.wicket.Page;
import org.apache.wicket.markup.html.WebPage;
import org.apache.wicket.protocol.http.WebApplication;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

// a sketch: the hand-drawn skin until the components are applied
@Component
public class WicketApplication extends WebApplication {

	private final Skin skin;

	public WicketApplication(@Value("${app.skin:sketch}") String skin) {
		this.skin = Skin.valueOf(skin.toUpperCase());
	}

	@Override
	public Class<? extends Page> getHomePage() {
		return HomePage.class;
	}

	@Override
	protected void init() {
		super.init();
		Shadwick.install(this).setSkin(this.skin);
	}

	public static class HomePage extends WebPage {
	}
}
