package com.example.shop.ordering.control;

import java.util.List;

import com.example.shop.ordering.boundary.OrdersPage;
import com.example.shop.ordering.entity.OrderShipped;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

// named after its stereotype, injected through a field, calling its own transactional method,
// holding a transaction outside the boundary, and using its own boundary
@Service
public class OrderService {

	@Autowired
	private ApplicationEventPublisher events;

	public void shipAll(List<String> ids) {
		for (String id : ids) {
			ship(id);
		}
	}

	@Transactional
	public void ship(String id) {
		events.publishEvent(new OrderShipped(id));
	}

	public Class<OrdersPage> page() {
		return OrdersPage.class;
	}
}
