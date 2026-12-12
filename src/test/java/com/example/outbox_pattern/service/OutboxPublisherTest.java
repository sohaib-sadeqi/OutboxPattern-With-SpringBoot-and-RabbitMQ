package com.example.outbox_pattern.service;

import com.example.outbox_pattern.entity.OutboxEvent;
import com.example.outbox_pattern.entity.OutboxStatus;
import com.example.outbox_pattern.repository.OutboxRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.amqp.rabbit.core.RabbitTemplate;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class OutboxPublisherTest {

    @Mock
    private OutboxRepository outboxRepository;

    @Mock
    private RabbitTemplate rabbitTemplate; 

    @InjectMocks
    private OutboxPublisher outboxPublisher; 

    @Test
    void shouldMarkEventAsFailed_WhenRabbitMQFailsThreeTimes() {
        // 1. Arrange
        OutboxEvent event = new OutboxEvent();
        event.setId(UUID.randomUUID());
        event.setStatus(OutboxStatus.PENDING);
        event.setRetryCount(2);
        event.setPayload("{\"orderId\": 1}");

        when(outboxRepository.findByStatus(OutboxStatus.PENDING)).thenReturn(List.of(event));

        doThrow(new RuntimeException("RabbitMQ is down"))
                .when(rabbitTemplate).convertAndSend(
                        anyString(),
                        anyString(),
                        any(Object.class),
                        any(org.springframework.amqp.rabbit.connection.CorrelationData.class));

        // 2. Act
        outboxPublisher.publishPendingEvents();

        // 3. Assert
        assertEquals(3, event.getRetryCount()); 
        assertEquals(OutboxStatus.FAILED, event.getStatus()); 
        verify(outboxRepository, times(1)).save(event); 
    }
}