package com.example.order.repository;

import com.example.order.domain.Order;
import org.springframework.data.jpa.repository.JpaRepository;
import com.example.order.domain.OrderStatus;
import java.time.Instant;
import java.util.List;

import java.util.UUID;

public interface OrderRepository extends JpaRepository<Order, UUID> {
    List<Order> findByStatusAndCreatedAtBefore(OrderStatus status, Instant threshold);
}
