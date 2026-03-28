// ─────────────────────────────────────────────────────────────────────────────
// FILE: order-service/src/main/java/com/aptota/orderservice/kafka/event/OrderEvent.java
// ─────────────────────────────────────────────────────────────────────────────
package com.aptota.orderservice.kafka.event;

import com.fasterxml.jackson.annotation.JsonSubTypes;
import com.fasterxml.jackson.annotation.JsonTypeInfo;

/**
 * Root sealed type for all order domain events.
 * Jackson polymorphic typing lets the consumer deserialize
 * without knowing the concrete class upfront.
 */
@JsonTypeInfo(use = JsonTypeInfo.Id.NAME, property = "eventType")
@JsonSubTypes({
    @JsonSubTypes.Type(value = OrderCreatedEvent.class, name = "ORDER_CREATED"),
    @JsonSubTypes.Type(value = OrderUpdatedEvent.class, name = "ORDER_UPDATED")
})
public sealed interface OrderEvent
    permits OrderCreatedEvent, OrderUpdatedEvent {

    String eventId();       // UUID — for idempotency checks
    String orderId();
    String eventType();
    long   occurredAt();    // epoch millis
}
