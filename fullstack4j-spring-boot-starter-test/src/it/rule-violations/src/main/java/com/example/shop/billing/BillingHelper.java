package com.example.shop.billing;

// a class next to the component's spec
public class BillingHelper {

	public String number(String orderId) {
		return "INV-" + orderId;
	}
}
