package com.example.orders.producer;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

/**
 * Declares the topic. Spring Boot's auto-configured KafkaAdmin creates it on startup
 * if it does not exist yet, so no manual topic creation is needed.
 */
@Configuration
public class KafkaTopicConfig {

    @Bean
    public NewTopic orderEventsTopic(@Value("${orders.topic}") String topic) {
        // 3 partitions allow up to 3 consumers in one group to share the load.
        // Replication factor 1 because the local setup has a single broker.
        return TopicBuilder.name(topic).partitions(3).replicas(1).build();
    }
}
