package com.example.shop.billing.control;

import com.example.shop.ordering.boundary.OrdersPage;

// another component's boundary
public class Ledger {

	public Class<OrdersPage> ordersPage() {
		return OrdersPage.class;
	}
}
