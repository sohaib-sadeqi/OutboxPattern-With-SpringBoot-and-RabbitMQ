package com.example.outbox_pattern.repository;

import com.example.outbox_pattern.entity.Order;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.UUID;

public interface OrderRepository extends JpaRepository<Order, UUID> {
    
}
