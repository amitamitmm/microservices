package com.aptota.orderservice.service.impl;

import com.aptota.orderservice.client.ProductServiceClient;
import com.aptota.orderservice.client.UserServiceClient;
import com.aptota.orderservice.dto.request.OrderItemRequest;
import com.aptota.orderservice.dto.request.OrderRequest;
import com.aptota.orderservice.dto.request.StockUpdateRequest;
import com.aptota.orderservice.dto.response.*;
import com.aptota.orderservice.entity.Order;
import com.aptota.orderservice.entity.OrderItem;
import com.aptota.orderservice.enums.OrderStatus;
import com.aptota.orderservice.exception.InsufficientStockException;
import com.aptota.orderservice.exception.OrderNotFoundException;
import com.aptota.orderservice.kafka.event.OrderCreatedEvent;          // ← NEW
import com.aptota.orderservice.kafka.producer.OrderEventPublisher;     // ← NEW
import com.aptota.orderservice.repository.OrderRepository;
import com.aptota.orderservice.service.OrderService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Random;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
@Transactional
public class OrderServiceImpl implements OrderService {

    private final OrderRepository      orderRepository;
    private final ProductServiceClient productServiceClient;
    private final UserServiceClient    userServiceClient;
    private final OrderEventPublisher  orderEventPublisher;   // ← NEW (injected by @RequiredArgsConstructor)

    @Override
    public OrderResponse createOrder(OrderRequest request) {
        log.info("Creating order | userId: {}", request.getUserId());

        // ── 1. Validate user ──────────────────────────────────────────────────
        UserResponse user = userServiceClient.getUserById(request.getUserId());
        if (user == null) {
            throw new RuntimeException("User not found with id: " + request.getUserId());
        }
        log.info("User validated | userId: {} | username: {}", request.getUserId(), user.getUsername());

        // ── 2. Build order items & total ──────────────────────────────────────
        List<OrderItem> orderItems   = buildOrderItems(request.getOrderItems());
        BigDecimal      totalAmount  = orderItems.stream()
                .map(OrderItem::getTotalPrice)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        log.info("Order items built | count: {} | totalAmount: {}", orderItems.size(), totalAmount);

        // ── 3. Persist order ──────────────────────────────────────────────────
        Order order = Order.builder()
                .orderNumber(generateOrderNumber())
                .userId(request.getUserId())
                .status(OrderStatus.PENDING)
                .totalAmount(totalAmount)
                .shippingAddress(request.getShippingAddress())
                .paymentMethod(request.getPaymentMethod())
                .notes(request.getNotes())
                .orderItems(orderItems)
                .build();

        orderItems.forEach(item -> item.setOrder(order));

        Order savedOrder = orderRepository.save(order);
        log.info("Order saved | orderId: {} | orderNumber: {}", savedOrder.getId(), savedOrder.getOrderNumber());

        // ── 4. Reduce stock ───────────────────────────────────────────────────
        List<StockUpdateRequest> stockUpdates = request.getOrderItems().stream()
                .map(item -> StockUpdateRequest.builder()
                        .productId(item.getProductId())
                        .quantity(item.getQuantity())
                        .build())
                .toList();
        log.info("Reducing stock in batch | products count: {}", stockUpdates.size());
        productServiceClient.reduceStockBatch(stockUpdates);

        // ── 5. Publish OrderCreatedEvent to Kafka ─────────────────────────────
        // Done AFTER save + stock reduction so we never emit an event for a
        // failed order. On a crash here the event is missed — acceptable for
        // at-least-once; use Transactional Outbox for zero-miss guarantee.
        publishOrderCreatedEvent(savedOrder, user);

        log.info("Order created successfully | orderId: {} | orderNumber: {}", savedOrder.getId(), savedOrder.getOrderNumber());
        return mapToResponse(savedOrder, user);
    }

    // ─── Kafka event helper ───────────────────────────────────────────────────

    /**
     * Builds an {@link OrderCreatedEvent} from the persisted order and
     * hands it off to the publisher.  Kept private — callers only see
     * {@code createOrder}; the Kafka concern is fully encapsulated here.
     */
    private void publishOrderCreatedEvent(Order order, UserResponse user) {
        try {
            List<OrderCreatedEvent.Item> eventItems = order.getOrderItems().stream()
                    .map(item -> new OrderCreatedEvent.Item(
                            item.getProductId().toString(),
                            item.getProductName(),
                            item.getQuantity(),
                            item.getUnitPrice()))
                    .toList();

            OrderCreatedEvent event = new OrderCreatedEvent(
                    UUID.randomUUID().toString(),               // eventId  — unique per publish attempt
                    order.getId().toString(),                   // orderId
                    order.getUserId().toString(),               // customerId
                    eventItems,
                    order.getTotalAmount(),
                    "INR",                                      // currency — externalise to config/request if needed
                    order.getStatus().name(),                   // status   → "PENDING"
                    Instant.now().toEpochMilli()                // occurredAt
            );

            orderEventPublisher.publishOrderCreated(event);

            log.info("OrderCreatedEvent published | orderId: {} | eventId: {}",
                    order.getId(), event.eventId());

        } catch (Exception ex) {
            // ⚠️  Do NOT let a Kafka failure roll back the DB transaction.
            // The order is already saved and stock already reduced.
            // Log + alert so ops can replay from the DLT or outbox.
            log.error("Failed to publish OrderCreatedEvent | orderId: {} | reason: {}",
                    order.getId(), ex.getMessage(), ex);
        }
    }

    // ─── All existing methods below — unchanged ───────────────────────────────

    @Override
    @Transactional(readOnly = true)
    public OrderResponse getOrderById(Long id) {
        log.info("Fetching order with id: {}", id);
        Order order = findOrderById(id);
        UserResponse user = userServiceClient.getUserById(order.getUserId());
        return mapToResponse(order, user);
    }

    @Override
    @Transactional(readOnly = true)
    public OrderResponse getOrderByOrderNumber(String orderNumber) {
        log.info("Fetching order with order number: {}", orderNumber);
        Order order = orderRepository.findByOrderNumber(orderNumber)
                .orElseThrow(() -> new OrderNotFoundException(
                        "Order not found with order number: " + orderNumber));
        UserResponse user = userServiceClient.getUserById(order.getUserId());
        return mapToResponse(order, user);
    }

    @Override
    @Transactional(readOnly = true)
    public List<OrderResponse> getAllOrders() {
        log.info("Fetching all orders");
        return orderRepository.findAll().stream()
                .map(order -> mapToResponse(order, userServiceClient.getUserById(order.getUserId())))
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public List<OrderResponse> getOrdersByUserId(Long userId) {
        log.info("Fetching orders for user id: {}", userId);
        UserResponse user = userServiceClient.getUserById(userId);
        return orderRepository.findRecentOrdersByUser(userId).stream()
                .map(order -> mapToResponse(order, user))
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public List<OrderResponse> getOrdersByStatus(OrderStatus status) {
        log.info("Fetching orders with status: {}", status);
        return orderRepository.findByStatus(status).stream()
                .map(order -> mapToResponse(order, userServiceClient.getUserById(order.getUserId())))
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public List<OrderResponse> getOrdersByUserIdAndStatus(Long userId, OrderStatus status) {
        log.info("Fetching orders for user id: {} with status: {}", userId, status);
        UserResponse user = userServiceClient.getUserById(userId);
        return orderRepository.findByUserIdAndStatus(userId, status).stream()
                .map(order -> mapToResponse(order, user))
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public List<OrderResponse> getOrdersBetweenDates(LocalDateTime startDate, LocalDateTime endDate) {
        log.info("Fetching orders between {} and {}", startDate, endDate);
        return orderRepository.findOrdersBetweenDates(startDate, endDate).stream()
                .map(order -> mapToResponse(order, userServiceClient.getUserById(order.getUserId())))
                .collect(Collectors.toList());
    }

    @Override
    public OrderResponse updateOrderStatus(Long id, OrderStatus status) {
        log.info("Updating order status to {} for order id: {}", status, id);
        Order order = findOrderById(id);

        if (order.getStatus() == OrderStatus.CANCELLED || order.getStatus() == OrderStatus.DELIVERED) {
            throw new RuntimeException("Cannot update status of a " + order.getStatus() + " order");
        }

        order.setStatus(status);
        Order updatedOrder = orderRepository.save(order);
        UserResponse user  = userServiceClient.getUserById(order.getUserId());

        log.info("Order status updated to {} for order id: {}", status, id);
        return mapToResponse(updatedOrder, user);
    }

    @Override
    public void cancelOrder(Long id) {
        log.info("Cancelling order with id: {}", id);
        Order order = findOrderById(id);

        if (order.getStatus() == OrderStatus.SHIPPED || order.getStatus() == OrderStatus.DELIVERED) {
            throw new RuntimeException("Cannot cancel order that is already " + order.getStatus());
        }

        order.setStatus(OrderStatus.CANCELLED);
        orderRepository.save(order);
        log.info("Order cancelled successfully with id: {}", id);
    }

    // ─── Helper Methods ───────────────────────────────────────────────────────

    private List<OrderItem> buildOrderItems(List<OrderItemRequest> itemRequests) {
        return itemRequests.stream().map(itemRequest -> {
            ProductResponse product = productServiceClient.getProductById(itemRequest.getProductId());

            if (product == null) {
                throw new RuntimeException("Product not found with id: " + itemRequest.getProductId());
            }
            if (!product.isInStock() || product.getQuantity() < itemRequest.getQuantity()) {
                throw new InsufficientStockException(
                        "Insufficient stock for product: " + product.getName()
                                + ". Available: " + product.getQuantity()
                                + ", Requested: " + itemRequest.getQuantity());
            }

            BigDecimal totalPrice = product.getPrice()
                    .multiply(BigDecimal.valueOf(itemRequest.getQuantity()));

            return OrderItem.builder()
                    .productId(product.getId())
                    .productName(product.getName())
                    .productSku(product.getSku())
                    .quantity(itemRequest.getQuantity())
                    .unitPrice(product.getPrice())
                    .totalPrice(totalPrice)
                    .build();
        }).collect(Collectors.toList());
    }

    private String generateOrderNumber() {
        String timestamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss"));
        int random = new Random().nextInt(9000) + 1000;
        return "ORD-" + timestamp + "-" + random;
    }

    private Order findOrderById(Long id) {
        return orderRepository.findById(id)
                .orElseThrow(() -> new OrderNotFoundException(id));
    }

    // ─── Mapper Methods ───────────────────────────────────────────────────────

    private OrderResponse mapToResponse(Order order, UserResponse user) {
        return OrderResponse.builder()
                .id(order.getId())
                .orderNumber(order.getOrderNumber())
                .userId(order.getUserId())
                .userName(user != null ? user.getFirstName() + " " + user.getLastName() : "N/A")
                .userEmail(user != null ? user.getEmail() : "N/A")
                .status(order.getStatus())
                .totalAmount(order.getTotalAmount())
                .shippingAddress(order.getShippingAddress())
                .paymentMethod(order.getPaymentMethod())
                .notes(order.getNotes())
                .orderItems(order.getOrderItems().stream()
                        .map(this::mapItemToResponse)
                        .collect(Collectors.toList()))
                .createdAt(order.getCreatedAt())
                .updatedAt(order.getUpdatedAt())
                .build();
    }

    private OrderItemResponse mapItemToResponse(OrderItem item) {
        return OrderItemResponse.builder()
                .id(item.getId())
                .productId(item.getProductId())
                .productName(item.getProductName())
                .productSku(item.getProductSku())
                .quantity(item.getQuantity())
                .unitPrice(item.getUnitPrice())
                .totalPrice(item.getTotalPrice())
                .build();
    }
}