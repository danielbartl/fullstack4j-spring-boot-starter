package com.example.shop.ordering.boundary;

import com.example.shop.ordering.control.OrderDesk;
import com.example.shop.ordering.entity.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class Orders {

	private final OrderDesk desk;

	Orders(OrderDesk desk) {
		this.desk = desk;
	}

	@Transactional
	public Order place(String customer, int amount) {
		return desk.place(customer, amount);
	}
}
