package com.example.orders.producer;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/** One product line inside an order. */
@JsonIgnoreProperties(ignoreUnknown = true)
public record OrderItem(String productId, String productName, int quantity, double unitPrice) { }
