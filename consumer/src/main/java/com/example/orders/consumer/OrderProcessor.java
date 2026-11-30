package com.example.orders.consumer;

import java.util.Collection;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

/**
 * Business logic: keeps the latest known state of every order (an in-memory "order store")
 * and applies incoming events to it.
 *
 * Rules:
 *  - A forward step (NEW->PROCESSING, PROCESSING->COMPLETED) is applied.
 *  - A duplicate or older status is ignored (Kafka is at-least-once, so duplicates can happen).
 *  - A skipped step (e.g. NEW->COMPLETED) is applied but logged as a warning.
 *  - If the first event seen for an order is not NEW (consumer joined late), it is accepted.
 *
 * In a real system the Map would be a database table.
 */
@Service
public class OrderProcessor {

    private static final Logger log = LoggerFactory.getLogger(OrderProcessor.class);

    private final Map<String, Order> store = new ConcurrentHashMap<>();

    public void process(Order event) {
        Order current = store.get(event.orderId());

        if (current == null) {
            store.put(event.orderId(), event);
            log.info("RECEIVED {} {} customer={} items={} total=${}", event.orderId(), event.status(),
                    event.customerId(), event.products().size(), String.format("%.2f", event.total()));
            return;
        }
        /**
         * Example: incoming PROCESSING (1), while current NEW (0)
         * 1 <= 0 is false, so we continue to the next check
         */
        if (event.status().ordinal() <= current.status().ordinal()) {
            // Example: incoming NEW (0), while current COMPLETED (2)
            // 0 <= 2 is true, so do nothing
            log.info("IGNORED  {} {} stale/duplicate (already {})", event.orderId(), event.status(), current.status());
            return;
        }

        /**
         * Example: incoming COMPLETED (2), while current NEW (0)
         * 2 > 0 + 1 is true, so log a warning about the skipped PROCESSING (1) step
         * eg. WARNING <orderId> skipped a step: NEW -> COMPLETED
         */
        if (event.status().ordinal() > current.status().ordinal() + 1) {
            log.warn("WARNING  {} skipped a step: {} -> {}", event.orderId(), current.status(), event.status());
        }

        store.put(event.orderId(), event);
        log.info("UPDATED  {} {} -> {}", event.orderId(), current.status(), event.status());
    }

    public Collection<Order> findAll() {
        return store.values();
    }

    public Order findById(String orderId) {
        return store.get(orderId);
    }
}
