package com.example.shop.ordering.control;

import com.example.shop.ordering.entity.Order;
import com.example.shop.ordering.entity.OrderPlaced;
import com.example.shop.ordering.entity.OrderRepository;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;

@Component
public class OrderDesk {

	private final OrderRepository orders;

	private final ApplicationEventPublisher events;

	OrderDesk(OrderRepository orders, ApplicationEventPublisher events) {
		this.orders = orders;
		this.events = events;
	}

	public Order place(String customer, int amount) {
		Order order = orders.save(new Order(null, customer, amount));
		events.publishEvent(new OrderPlaced(customer, amount));
		return order;
	}
}
