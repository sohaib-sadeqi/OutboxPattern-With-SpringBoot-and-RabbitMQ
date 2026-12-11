package com.example.outbox_pattern.service;

import java.time.LocalDateTime;

import com.example.outbox_pattern.outbox.CreateOrderRequest;
import com.example.outbox_pattern.entity.Order;
import com.example.outbox_pattern.entity.OutboxEvent;
import com.example.outbox_pattern.entity.OutboxStatus;
import com.example.outbox_pattern.repository.OrderRepository;
import com.example.outbox_pattern.repository.OutboxRepository;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;


@Service
public class OrderService {
    
    private final OrderRepository orderRepository;
    private final OutboxRepository outboxRepository;
    private final ObjectMapper objectMapper;
    
    public OrderService(OrderRepository orderRepository, OutboxRepository outboxRepository, ObjectMapper objectMapper) {
        this.orderRepository = orderRepository;
        this.outboxRepository = outboxRepository;
        this.objectMapper = objectMapper;
    }

    @Transactional
    public Order createOrder(CreateOrderRequest request) {
        Order order = new Order();
        order.setProductId(request.productId());
        order.setProductName(request.productName());
        order.setCustomerId(request.customerId());
        order.setCustomerEmail(request.customerEmail());
        order.setPrice(request.price());
        order.setCreatedAt(LocalDateTime.now());

        Order savedOrder = orderRepository.save(order);

        String payload;
        try {
            payload = objectMapper.writeValueAsString(savedOrder);
        } catch (JsonProcessingException e) {
            throw new RuntimeException("Failed to serialize order", e);
        }

        OutboxEvent outboxEvent = new OutboxEvent();
        outboxEvent.setAggregateId(savedOrder.getId().toString());
        outboxEvent.setEventType("ORDER_CREATED");
        outboxEvent.setPayload(payload);
        outboxEvent.setStatus(OutboxStatus.PENDING);
        outboxEvent.setCreatedAt(LocalDateTime.now());

        outboxRepository.save(outboxEvent);

        return savedOrder;
    }
}
