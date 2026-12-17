package com.example.shop.billing.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;

@Entity
public class Invoice {

	@Id
	@GeneratedValue
	private Long id;

	private String customer;

	private int amount;

	protected Invoice() {
	}

	public static Invoice raisedFor(String customer, int amount) {
		Invoice invoice = new Invoice();
		invoice.customer = customer;
		invoice.amount = amount;
		return invoice;
	}

	public InvoiceLine line() {
		return new InvoiceLine(this.customer, this.amount);
	}
}
