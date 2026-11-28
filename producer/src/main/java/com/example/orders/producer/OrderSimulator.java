package com.example.orders.producer;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Simulates the e-commerce platform. On every timer tick it either places a new order (NEW)
 * or advances a random in-flight order (NEW -> PROCESSING -> COMPLETED), publishing an event each time.
 * This interleaves new orders and status updates so the consumer sees a realistic stream.
 */
@Component
public class OrderSimulator {

    private final OrderGenerator generator;
    private final OrderEventPublisher publisher;
    private final boolean enabled;
    private final int maxOrders;

    /** Orders that are not COMPLETED yet. */
    private final Map<String, Order> inFlight = new LinkedHashMap<>();
    private int created = 0;

    public OrderSimulator(OrderGenerator generator, OrderEventPublisher publisher,
                          @Value("${simulator.enabled}") boolean enabled,
                          @Value("${simulator.order-count}") int maxOrders) {
        this.generator = generator;
        this.publisher = publisher;
        this.enabled = enabled;
        this.maxOrders = maxOrders;
    }

    /** Runs every simulator.interval-ms milliseconds (see application.yml). */
    @Scheduled(fixedDelayString = "${simulator.interval-ms}")
    public synchronized void tick() {
        if (!enabled) {
            return;
        }
        boolean canCreate = created < maxOrders;
        if (!canCreate && inFlight.isEmpty()) {
            return;   // all simulated orders are completed
        }
        if (canCreate && (inFlight.isEmpty() || generator.chance(0.5))) {
            placeOrder();
        } else {
            advanceRandomOrder();
        }
    }

    /** Creates a NEW order, publishes it, and tracks it so it is moved forward later. */
    public synchronized Order placeOrder() {
        Order order = generator.newOrder();
        inFlight.put(order.orderId(), order);
        created++;
        publisher.publish(order);
        return order;
    }

    private void advanceRandomOrder() {
        Order current = generator.pick(new ArrayList<>(inFlight.values()));
        OrderStatus next = current.status() == OrderStatus.NEW ? OrderStatus.PROCESSING : OrderStatus.COMPLETED;
        Order updated = current.withStatus(next);
        if (next == OrderStatus.COMPLETED) {
            inFlight.remove(updated.orderId());
        } else {
            inFlight.put(updated.orderId(), updated);
        }
        publisher.publish(updated);
    }
}
