// ─────────────────────────────────────────────────────────────────────────────
// FILE: order-service/src/main/java/com/aptota/orderservice/kafka/producer/OrderEventPublisher.java
// ─────────────────────────────────────────────────────────────────────────────
package com.aptota.orderservice.kafka.producer;

import com.aptota.orderservice.kafka.config.KafkaTopicConfig;
import com.aptota.orderservice.kafka.event.OrderCreatedEvent;
import com.aptota.orderservice.kafka.event.OrderEvent;
import com.aptota.orderservice.kafka.event.OrderUpdatedEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.apache.kafka.common.header.internals.RecordHeader;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.util.concurrent.CompletableFuture;

@Slf4j
@Component
@RequiredArgsConstructor
public class OrderEventPublisher {

    private final KafkaTemplate<String, OrderEvent> kafkaTemplate;

    /**
     * Publish an OrderCreatedEvent.
     * Key = orderId → guarantees all events for the same order
     * land on the same partition → preserving per-order ordering.
     */
    public void publishOrderCreated(OrderCreatedEvent event) {
        publish(event);
    }

    public void publishOrderUpdated(OrderUpdatedEvent event) {
        publish(event);
    }

    // ── Core send logic ───────────────────────────────────────────────────────

    private void publish(OrderEvent event) {
        ProducerRecord<String, OrderEvent> record = buildRecord(event);

        CompletableFuture<SendResult<String, OrderEvent>> future =
            kafkaTemplate.send(record);

        future.whenComplete((result, ex) -> {
            if (ex != null) {
                // Spring Kafka will retry per the producer config (retries=MAX_VALUE)
                // This callback fires only after all retries are exhausted.
                log.error("[KAFKA] Failed to publish {} | orderId={} | eventId={}",
                    event.eventType(), event.orderId(), event.eventId(), ex);
                // In production: push to an outbox table or alert via metrics
            } else {
                var meta = result.getRecordMetadata();
                log.info("[KAFKA] Published {} | orderId={} | topic={} | partition={} | offset={}",
                    event.eventType(),
                    event.orderId(),
                    meta.topic(),
                    meta.partition(),
                    meta.offset());
            }
        });
    }

    private ProducerRecord<String, OrderEvent> buildRecord(OrderEvent event) {
        var record = new ProducerRecord<>(
            KafkaTopicConfig.ORDER_EVENTS_TOPIC,
            null,                // partition — let partitioner decide based on key
            event.occurredAt(),  // timestamp — use domain event time, not wall clock
            event.orderId(),     // key — murmur2(orderId) % numPartitions
            (OrderEvent) event
        );

        // Add custom headers for routing/filtering without deserializing the value
        record.headers().add(new RecordHeader("eventType",
            event.eventType().getBytes(StandardCharsets.UTF_8)));
        record.headers().add(new RecordHeader("eventId",
            event.eventId().getBytes(StandardCharsets.UTF_8)));
        record.headers().add(new RecordHeader("source", "order-service".getBytes(StandardCharsets.UTF_8)));

        return record;
    }
}
