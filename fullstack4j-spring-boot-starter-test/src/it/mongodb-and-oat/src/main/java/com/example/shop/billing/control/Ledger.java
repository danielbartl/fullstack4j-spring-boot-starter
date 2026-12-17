package com.example.shop.billing.control;

import java.util.List;

import com.example.shop.billing.entity.Invoice;
import com.example.shop.billing.entity.InvoiceRepository;
import org.springframework.stereotype.Component;

@Component
public class Ledger {

	private final InvoiceRepository invoices;

	Ledger(InvoiceRepository invoices) {
		this.invoices = invoices;
	}

	public void raise(String customer, int amount) {
		invoices.save(new Invoice(null, customer, amount));
	}

	public List<Invoice> page(long first, long count) {
		return invoices.findAll().stream().skip(first).limit(count).toList();
	}

	public long count() {
		return invoices.count();
	}
}
