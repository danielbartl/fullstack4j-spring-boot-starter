package com.example.shop.ordering.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "orders")
public class Order {

	@Id
	@GeneratedValue
	private Long id;

	private String customer;

	private int amount;

	protected Order() {
	}

	public static Order placedBy(String customer, int amount) {
		if (amount <= 0) {
			throw new IllegalArgumentException("An order has a positive amount");
		}
		Order order = new Order();
		order.customer = customer;
		order.amount = amount;
		return order;
	}

	public OrderPlaced placed() {
		return new OrderPlaced(this.customer, this.amount);
	}
}
