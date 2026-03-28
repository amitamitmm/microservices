// ─────────────────────────────────────────────────────────────────────────────
// FILE: order-service/src/main/java/com/aptota/orderservice/kafka/event/OrderUpdatedEvent.java
// ─────────────────────────────────────────────────────────────────────────────
package com.aptota.orderservice.kafka.event;

/**
 * Emitted when an existing order's status changes
 * (e.g. PENDING → CONFIRMED → SHIPPED → DELIVERED).
 */
public record OrderUpdatedEvent(
    String eventId,
    String orderId,
    String customerId,
    String previousStatus,
    String newStatus,
    String updatedBy,       // userId or "SYSTEM"
    String reason,          // optional human-readable reason
    long   occurredAt
) implements OrderEvent {

    @Override public String eventType() { return "ORDER_UPDATED"; }
}
