package com.example.outbox_pattern.service;

import com.example.outbox_pattern.entity.Order;
import com.example.outbox_pattern.entity.OutboxEvent;
import com.example.outbox_pattern.entity.OutboxStatus;
import com.example.outbox_pattern.outbox.CreateOrderRequest;
import com.example.outbox_pattern.repository.OrderRepository;
import com.example.outbox_pattern.repository.OutboxRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class OrderServiceTest {

    @Mock
    private OrderRepository orderRepository;

    @Mock
    private OutboxRepository outboxRepository;

    private ObjectMapper objectMapper;
    private OrderService orderService;

    @BeforeEach
    void setUp() {
        objectMapper = new ObjectMapper();
        objectMapper.registerModule(new JavaTimeModule());
        orderService = new OrderService(orderRepository, outboxRepository, objectMapper);
    }

    @Test
    void shouldSaveOrderAndPendingOutboxEvent() {
        // 1. Arrange
        CreateOrderRequest request = new CreateOrderRequest(
                "10",
                "test@example.com",  
                "1",
                "Mechanical Keyboard",    
                BigDecimal.valueOf(120) 
        );

        when(orderRepository.save(any(Order.class))).thenAnswer(invocation -> {
            Order saved = invocation.getArgument(0);
            saved.setId(UUID.randomUUID());
            return saved;
        });

        // 2. Act
        Order result = orderService.createOrder(request);

        // 3. Assert
        assertNotNull(result.getId());
        verify(orderRepository, times(1)).save(any(Order.class));

        ArgumentCaptor<OutboxEvent> outboxCaptor = ArgumentCaptor.forClass(OutboxEvent.class);
        verify(outboxRepository, times(1)).save(outboxCaptor.capture());

        OutboxEvent savedEvent = outboxCaptor.getValue();
        assertEquals(OutboxStatus.PENDING, savedEvent.getStatus());
        assertEquals("ORDER_CREATED", savedEvent.getEventType());
        assertEquals(result.getId().toString(), savedEvent.getAggregateId());
        assertTrue(savedEvent.getPayload().contains("Mechanical Keyboard"));
    }
}