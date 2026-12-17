package com.example.shop.billing.boundary;

import dev.jbaby.fullstack4j.springboot.WicketMounts;
import org.apache.wicket.protocol.http.WebApplication;
import org.springframework.stereotype.Component;

@Component
class BillingMounts implements WicketMounts {

	@Override
	public void mount(WebApplication application) {
		application.mountPage("/invoices", InvoicesPage.class);
	}
}
