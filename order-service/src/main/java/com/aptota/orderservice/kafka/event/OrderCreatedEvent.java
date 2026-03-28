// ─────────────────────────────────────────────────────────────────────────────
// FILE: order-service/src/main/java/com/aptota/orderservice/kafka/event/OrderCreatedEvent.java
// ─────────────────────────────────────────────────────────────────────────────
package com.aptota.orderservice.kafka.event;

import java.math.BigDecimal;
import java.util.List;

/**
 * Emitted when a new order is placed.
 * Immutable record — safe to pass across threads.
 */
public record OrderCreatedEvent(
    String      eventId,
    String      orderId,
    String      customerId,
    List<Item>  items,
    BigDecimal  totalAmount,
    String      currency,
    String      status,         // e.g. "PENDING"
    long        occurredAt
) implements OrderEvent {

    @Override public String eventType() { return "ORDER_CREATED"; }

    public record Item(
        String     productId,
        String     productName,
        int        quantity,
        BigDecimal unitPrice
    ) {}
}
