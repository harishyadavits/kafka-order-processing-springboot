package com.example.orders.producer;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

/** Entry point of the producer. @EnableScheduling activates the order simulator's timer. */
@SpringBootApplication
@EnableScheduling
public class OrderProducerApplication {
    public static void main(String[] args) {
        SpringApplication.run(OrderProducerApplication.class, args);
    }
}
