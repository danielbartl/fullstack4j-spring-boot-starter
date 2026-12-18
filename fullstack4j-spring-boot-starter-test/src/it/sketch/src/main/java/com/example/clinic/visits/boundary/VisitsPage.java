package com.example.clinic.visits.boundary;

import java.util.List;

import com.example.clinic.visits.entity.Visit;
import org.apache.wicket.markup.html.WebPage;
import org.apache.wicket.markup.html.basic.Label;
import org.apache.wicket.markup.html.form.Form;
import org.apache.wicket.markup.html.form.TextField;
import org.apache.wicket.markup.html.list.ListItem;
import org.apache.wicket.markup.html.list.ListView;
import org.apache.wicket.model.LoadableDetachableModel;
import org.apache.wicket.model.Model;
import org.apache.wicket.spring.injection.annot.SpringBean;

public class VisitsPage extends WebPage {

	@SpringBean
	private Visits visits;

	@Override
	protected void onInitialize() {
		super.onInitialize();
		add(new ListView<>("visits", LoadableDetachableModel.of(() -> this.visits.upcoming())) {
			@Override
			protected void populateItem(ListItem<Visit> item) {
				item.add(new Label("patient", item.getModelObject().patient()),
						new Label("reason", item.getModelObject().reason()));
			}
		});
		var patient = new TextField<>("patient", Model.of(""));
		var reason = new TextField<>("reason", Model.of(""));
		add(new Form<Void>("book") {
			@Override
			protected void onSubmit() {
				VisitsPage.this.visits.book(patient.getModelObject(), reason.getModelObject());
			}
		}.add(patient, reason));
	}
}
