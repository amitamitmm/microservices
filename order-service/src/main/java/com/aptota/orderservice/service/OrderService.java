package com.aptota.orderservice.service;

import com.aptota.orderservice.dto.request.OrderRequest;
import com.aptota.orderservice.dto.response.OrderResponse;
import com.aptota.orderservice.enums.OrderStatus;

import java.time.LocalDateTime;
import java.util.List;

public interface OrderService {

    OrderResponse createOrder(OrderRequest request);
    OrderResponse getOrderById(Long id);
    OrderResponse getOrderByOrderNumber(String orderNumber);
    List<OrderResponse> getAllOrders();
    List<OrderResponse> getOrdersByUserId(Long userId);
    List<OrderResponse> getOrdersByStatus(OrderStatus status);
    List<OrderResponse> getOrdersByUserIdAndStatus(Long userId, OrderStatus status);
    List<OrderResponse> getOrdersBetweenDates(LocalDateTime startDate, LocalDateTime endDate);
    OrderResponse updateOrderStatus(Long id, OrderStatus status);
    void cancelOrder(Long id);
}