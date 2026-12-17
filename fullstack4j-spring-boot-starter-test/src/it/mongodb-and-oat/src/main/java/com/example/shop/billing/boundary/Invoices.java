package com.example.shop.billing.boundary;

import java.util.List;

import com.example.shop.billing.control.Ledger;
import com.example.shop.billing.entity.Invoice;
import com.example.shop.ordering.entity.OrderPlaced;
import org.springframework.modulith.events.ApplicationModuleListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

// where pages and ordering's events enter billing
@Component
public class Invoices {

	private final Ledger ledger;

	Invoices(Ledger ledger) {
		this.ledger = ledger;
	}

	@ApplicationModuleListener
	void on(OrderPlaced order) {
		ledger.raise(order.customer(), order.amount());
	}

	@Transactional(readOnly = true)
	public List<Invoice> page(long first, long count) {
		return ledger.page(first, count);
	}

	@Transactional(readOnly = true)
	public long count() {
		return ledger.count();
	}
}
