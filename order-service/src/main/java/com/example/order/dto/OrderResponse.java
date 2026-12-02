package com.example.order.dto;

import com.example.order.domain.Order;
import com.example.order.domain.OrderStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record OrderResponse(
        UUID id,
        String productId,
        int quantity,
        BigDecimal amount,
        String customerEmail,
        OrderStatus status,
        String cancelReason,
        Instant createdAt) {

    public static OrderResponse from(Order o) {
        return new OrderResponse(o.getId(), o.getProductId(), o.getQuantity(), o.getAmount(),
                o.getCustomerEmail(), o.getStatus(), o.getCancelReason(), o.getCreatedAt());
    }
}
