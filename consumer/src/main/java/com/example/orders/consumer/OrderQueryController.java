package com.example.orders.consumer;

import java.util.Collection;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Collectors;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Read-only endpoints so you can watch order statuses change in real time from a browser or curl. */
@RestController
@RequestMapping("/api/orders")
public class OrderQueryController {

    private final OrderProcessor processor;

    public OrderQueryController(OrderProcessor processor) {
        this.processor = processor;
    }

    /** GET /api/orders  - latest state of every order */
    @GetMapping
    public Collection<Order> all() {
        return processor.findAll();
    }

    /** GET /api/orders/summary  - number of orders per status */
    @GetMapping("/summary")
    public Map<OrderStatus, Long> summary() {
        return processor.findAll().stream()
                .collect(Collectors.groupingBy(Order::status, TreeMap::new, Collectors.counting()));
    }

    /** GET /api/orders/{id}  - one order */
    @GetMapping("/{id}")
    public ResponseEntity<Order> one(@PathVariable String id) {
        Order order = processor.findById(id);
        return order == null ? ResponseEntity.notFound().build() : ResponseEntity.ok(order);
    }
}
