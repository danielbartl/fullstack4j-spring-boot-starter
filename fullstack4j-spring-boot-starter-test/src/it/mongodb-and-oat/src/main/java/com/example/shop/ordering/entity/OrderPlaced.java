package com.example.shop.ordering.entity;

import org.springframework.modulith.NamedInterface;

// the one type other components see of ordering
@NamedInterface("events")
public record OrderPlaced(String customer, int amount) {
}
