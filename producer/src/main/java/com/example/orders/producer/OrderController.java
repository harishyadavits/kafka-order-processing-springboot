package com.example.orders.producer;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Optional REST endpoint to place an order by hand: POST http://localhost:8081/api/orders */
@RestController
@RequestMapping("/api/orders")
public class OrderController {

    private final OrderSimulator simulator;

    public OrderController(OrderSimulator simulator) {
        this.simulator = simulator;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Order placeOrder() {
        return simulator.placeOrder();
    }
}
