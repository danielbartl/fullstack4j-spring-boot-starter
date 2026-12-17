package com.example.shop.billing.boundary;

import org.springframework.data.mongodb.core.mapping.Document;

// a document outside entity
@Document
public record Note(String id, String text) {
}
