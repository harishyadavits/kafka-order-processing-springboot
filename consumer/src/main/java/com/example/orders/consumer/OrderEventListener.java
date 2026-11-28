package com.example.orders.consumer;

import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

/**
 * Subscribes to the order topic. Spring Kafka runs the poll loop in the background and calls
 * this method once per message. Offsets are committed after the method returns successfully
 * (listener.ack-mode=record), which gives at-least-once delivery.
 *
 * Malformed JSON is handled before this method is called: the ErrorHandlingDeserializer
 * (see application.yml) lets the container's error handler log and skip the bad record.
 */
@Component
public class OrderEventListener {

    private static final Logger log = LoggerFactory.getLogger(OrderEventListener.class);

    private final OrderProcessor processor;

    public OrderEventListener(OrderProcessor processor) {
        this.processor = processor;
    }

    // Consumers with the same groupId share the topic's partitions between them.
    @KafkaListener(topics = "${orders.topic}", groupId = "${spring.kafka.consumer.group-id}")
    public void onOrderEvent(ConsumerRecord<String, Order> record) {

        log.info("thread={} partition={} offset={} key={}",
                Thread.currentThread().getName(), record.partition(), record.offset(), record.key());

        Order event = record.value();
        if (event == null) {
            log.warn("Empty message at partition {} offset {}", record.partition(), record.offset());
            return;
        }
        processor.process(event);
    }
}
