package com.example.shop;

import com.example.shop.billing.boundary.InvoicesPage;
import dev.jbaby.shadwick.Shadwick;
import org.apache.wicket.Page;
import org.apache.wicket.protocol.http.WebApplication;
import org.springframework.stereotype.Component;

// mounts nothing: each component's boundary contributes its own mounts
@Component
public class WicketApplication extends WebApplication {

	@Override
	public Class<? extends Page> getHomePage() {
		return InvoicesPage.class;
	}

	@Override
	protected void init() {
		super.init();
		Shadwick.install(this);
	}
}
