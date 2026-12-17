package com.example.shop.billing.boundary;

import com.example.shop.billing.entity.InvoiceLine;
import dev.jbaby.shadwick.components.SwCard;
import org.apache.wicket.markup.html.WebPage;
import org.apache.wicket.markup.html.basic.Label;
import org.apache.wicket.markup.html.list.ListItem;
import org.apache.wicket.markup.html.list.ListView;
import org.apache.wicket.model.LoadableDetachableModel;
import org.apache.wicket.spring.injection.annot.SpringBean;
import org.springframework.modulith.NamedInterface;

// the home page: the root package names it, so it is exposed
@NamedInterface("home")
public class InvoicesPage extends WebPage {

	@SpringBean
	private Invoices invoices;

	@Override
	protected void onInitialize() {
		super.onInitialize();
		add(new SwCard("card").add(new ListView<>("lines", LoadableDetachableModel.of(() -> invoices.lines())) {
			@Override
			protected void populateItem(ListItem<InvoiceLine> item) {
				item.add(new Label("customer", item.getModelObject().customer()));
				item.add(new Label("amount", item.getModelObject().amount()));
			}
		}));
	}
}
