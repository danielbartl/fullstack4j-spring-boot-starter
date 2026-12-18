package com.example.shop.ordering.boundary;

import org.apache.wicket.markup.html.WebPage;
import org.apache.wicket.markup.html.form.Form;
import org.apache.wicket.markup.html.form.NumberTextField;
import org.apache.wicket.markup.html.form.TextField;
import org.apache.wicket.model.Model;
import org.apache.wicket.spring.injection.annot.SpringBean;

// places an order through the facade, the operation's caller
public class OrdersPage extends WebPage {

	@SpringBean
	private Orders orders;

	@Override
	protected void onInitialize() {
		super.onInitialize();
		var customer = new TextField<>("customer", Model.of(""));
		var amount = new NumberTextField<>("amount", Model.of(1), Integer.class);
		add(new Form<Void>("place") {
			@Override
			protected void onSubmit() {
				OrdersPage.this.orders.place(customer.getModelObject(), amount.getModelObject());
			}
		}.add(customer, amount));
	}
}
