// ─────────────────────────────────────────────────────────────────────────────
// FILE: order-service/src/main/java/com/aptota/orderservice/kafka/config/KafkaProducerConfig.java
// ─────────────────────────────────────────────────────────────────────────────
package com.aptota.orderservice.kafka.config;

import com.aptota.orderservice.kafka.event.OrderEvent;
import org.apache.kafka.clients.producer.ProducerConfig;
import org.apache.kafka.common.serialization.StringSerializer;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.core.DefaultKafkaProducerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.core.ProducerFactory;
import org.springframework.kafka.support.serializer.JsonSerializer;

import java.util.HashMap;
import java.util.Map;

@Configuration
public class KafkaProducerConfig {

    @Value("${spring.kafka.bootstrap-servers}")
    private String bootstrapServers;

    @Bean
    public ProducerFactory<String, OrderEvent> orderEventProducerFactory() {
        Map<String, Object> props = new HashMap<>();

        props.put(ProducerConfig.BOOTSTRAP_SERVERS_CONFIG, bootstrapServers);

        // Key: orderId as String; Value: OrderEvent as JSON
        props.put(ProducerConfig.KEY_SERIALIZER_CLASS_CONFIG,   StringSerializer.class);
        props.put(ProducerConfig.VALUE_SERIALIZER_CLASS_CONFIG, JsonSerializer.class);

        // ── Reliability ──────────────────────────────────────────────────────
        // acks=all → wait for all ISR replicas to acknowledge (at-least-once)
        props.put(ProducerConfig.ACKS_CONFIG, "all");

        // Idempotent producer: broker deduplicates retries within a session
        // Requires: acks=all, retries > 0, max.in.flight.requests.per.connection <= 5
        props.put(ProducerConfig.ENABLE_IDEMPOTENCE_CONFIG, true);
        props.put(ProducerConfig.RETRIES_CONFIG, Integer.MAX_VALUE);
        props.put(ProducerConfig.MAX_IN_FLIGHT_REQUESTS_PER_CONNECTION, 5);

        // ── Throughput tuning ────────────────────────────────────────────────
        // Accumulate records for up to 10ms or until batch is 32KB
        props.put(ProducerConfig.LINGER_MS_CONFIG, 10);
        props.put(ProducerConfig.BATCH_SIZE_CONFIG, 32 * 1024);     // 32 KB
        props.put(ProducerConfig.BUFFER_MEMORY_CONFIG, 32 * 1024 * 1024L); // 32 MB

        // LZ4 compression per batch — best speed/ratio balance
        props.put(ProducerConfig.COMPRESSION_TYPE_CONFIG, "lz4");

        // ── JSON type info ────────────────────────────────────────────────────
        // Embeds the Java class name in a header so consumer can deserialize
        // without extra config. Set to false if consumer uses a type mapping instead.
        props.put(JsonSerializer.ADD_TYPE_INFO_HEADERS, true);

        return new DefaultKafkaProducerFactory<>(props);
    }

    @Bean
    public KafkaTemplate<String, OrderEvent> kafkaTemplate() {
        return new KafkaTemplate<>(orderEventProducerFactory());
    }
}
