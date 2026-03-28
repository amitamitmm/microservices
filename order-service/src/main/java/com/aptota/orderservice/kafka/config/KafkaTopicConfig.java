// ─────────────────────────────────────────────────────────────────────────────
// FILE: order-service/src/main/java/com/aptota/orderservice/kafka/config/KafkaTopicConfig.java
// ─────────────────────────────────────────────────────────────────────────────
package com.aptota.orderservice.kafka.config;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

/**
 * Declares Kafka topics as Spring beans.
 * Spring Boot auto-detects NewTopic beans and creates them on startup
 * via KafkaAdmin — no manual kafka-topics.sh needed.
 */
@Configuration
public class KafkaTopicConfig {

    public static final String ORDER_EVENTS_TOPIC = "order-events";
    public static final String ORDER_EVENTS_DLT   = "order-events.DLT";   // Dead Letter Topic

    @Value("${kafka.topic.order-events.partitions:3}")
    private int partitions;

    @Value("${kafka.topic.order-events.replicas:1}")
    private short replicas;

    @Bean
    public NewTopic orderEventsTopic() {
        return TopicBuilder.name(ORDER_EVENTS_TOPIC)
            .partitions(partitions)
            .replicas(replicas)
            // Retain messages for 7 days regardless of consumer lag
            .config("retention.ms", String.valueOf(7 * 24 * 60 * 60 * 1000L))
            .build();
    }

    @Bean
    public NewTopic orderEventsDlt() {
        return TopicBuilder.name(ORDER_EVENTS_DLT)
            .partitions(1)
            .replicas(replicas)
            .config("retention.ms", String.valueOf(30L * 24 * 60 * 60 * 1000L)) // 30 days for DLT
            .build();
    }
}
