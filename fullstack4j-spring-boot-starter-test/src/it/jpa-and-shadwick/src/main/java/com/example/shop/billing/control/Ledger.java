package com.example.shop.billing.control;

import java.util.List;

import com.example.shop.billing.entity.Invoice;
import com.example.shop.billing.entity.InvoiceLine;
import com.example.shop.billing.entity.InvoiceRepository;
import org.springframework.stereotype.Component;

@Component
public class Ledger {

	private final InvoiceRepository invoices;

	Ledger(InvoiceRepository invoices) {
		this.invoices = invoices;
	}

	public void raise(String customer, int amount) {
		invoices.save(Invoice.raisedFor(customer, amount));
	}

	public List<InvoiceLine> lines() {
		return invoices.findAll().stream().map(Invoice::line).toList();
	}
}
