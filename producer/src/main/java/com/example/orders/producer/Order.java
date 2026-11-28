package com.example.orders.producer;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.time.Instant;
import java.util.List;

/**
 * The order event sent over Kafka as JSON. Each event is a full snapshot of the order
 * carrying its new status. Timestamp is an ISO-8601 string, e.g. 2026-11-24T10:15:30Z.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record Order(String orderId,
                    String customerId,
                    List<OrderItem> products,
                    String timestamp,
                    OrderStatus status) {

    /** Returns a copy of this order with a new status and a fresh timestamp. */
    public Order withStatus(OrderStatus newStatus) {
        return new Order(orderId, customerId, products, Instant.now().toString(), newStatus);
    }

    public double total() {
        return products == null ? 0 : products.stream().mapToDouble(p -> p.quantity() * p.unitPrice()).sum();
    }
}
