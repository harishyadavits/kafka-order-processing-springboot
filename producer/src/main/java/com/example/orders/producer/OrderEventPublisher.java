package com.example.orders.producer;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

/** Publishes order events to Kafka using Spring's KafkaTemplate. */
@Service
public class OrderEventPublisher {

    private static final Logger log = LoggerFactory.getLogger(OrderEventPublisher.class);

    private final KafkaTemplate<String, Order> kafkaTemplate;
    private final String topic;

    public OrderEventPublisher(KafkaTemplate<String, Order> kafkaTemplate,
                               @Value("${orders.topic}") String topic) {
        this.kafkaTemplate = kafkaTemplate;
        this.topic = topic;
    }

    /**
     * Sends one order event. The orderId is the message KEY: Kafka hashes the key to pick a
     * partition, so all events of one order land in the same partition and keep their order
     * (NEW before PROCESSING before COMPLETED). The Order is converted to JSON by JsonSerializer.
     */
    public void publish(Order order) {
        kafkaTemplate.send(topic, order.orderId(), order).whenComplete((result, ex) -> {
            if (ex != null) {
                log.error("Send failed for {}: {}", order.orderId(), ex.getMessage());
            } else {
                log.info("Sent  {} {} -> partition {}, offset {}", order.orderId(), order.status(),
                        result.getRecordMetadata().partition(), result.getRecordMetadata().offset());
            }
        });
    }
}
