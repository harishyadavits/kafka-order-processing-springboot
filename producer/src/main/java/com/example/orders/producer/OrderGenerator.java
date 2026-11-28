package com.example.orders.producer;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.UUID;
import org.springframework.stereotype.Component;

/** Generates synthetic orders. */
@Component
public class OrderGenerator {

    private static final String[][] CATALOG = {
        {"P100", "Wireless Mouse", "24.99"},
        {"P101", "Mechanical Keyboard", "89.50"},
        {"P102", "USB-C Hub", "39.00"},
        {"P103", "27-inch Monitor", "219.99"},
        {"P104", "Laptop Stand", "34.25"},
        {"P105", "Webcam HD", "59.90"},
    };

    private final Random random = new Random();

    /** Creates a brand-new order (status NEW) with 1-4 random products. */
    public Order newOrder() {
        List<OrderItem> items = new ArrayList<>();
        int lines = 1 + random.nextInt(4);
        for (int i = 0; i < lines; i++) {
            String[] p = CATALOG[random.nextInt(CATALOG.length)];
            items.add(new OrderItem(p[0], p[1], 1 + random.nextInt(3), Double.parseDouble(p[2])));
        }
        return new Order(
                "ORD-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase(),
                "CUST-" + (1000 + random.nextInt(50)),
                items,
                Instant.now().toString(),
                OrderStatus.NEW);
    }

    public boolean chance(double probability) {
        return random.nextDouble() < probability;
    }

    public <T> T pick(List<T> list) {
        return list.get(random.nextInt(list.size()));
    }
}
