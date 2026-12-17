package com.example.shop.billing.entity;

import java.io.Serializable;

// what pages show of an invoice: a detached, serializable record
public record InvoiceLine(String customer, int amount) implements Serializable {
}
