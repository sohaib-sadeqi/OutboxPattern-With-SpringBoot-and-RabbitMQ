package com.example.outbox_pattern.consumer;

import com.example.outbox_pattern.entity.ProcessedEvent;
import com.example.outbox_pattern.repository.ProcessedEventRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class OrderEventConsumerTest {

    @Mock
    private ProcessedEventRepository processedEventRepository;

    private ObjectMapper objectMapper;
    private OrderEventConsumer consumer;

    @BeforeEach
    void setUp() {
        objectMapper = new ObjectMapper();
        consumer = new OrderEventConsumer(processedEventRepository, objectMapper);
    }

    @Test
    void shouldSkipProcessing_WhenEventIsDuplicate() throws Exception {
        // 1. Arrange
        String duplicateEventId = "event-123";
        String payload = "{\"productName\": \"Laptop\", \"amount\": 1500}";

        when(processedEventRepository.existsById(duplicateEventId)).thenReturn(true);

        // 2. Act
        consumer.handleOrderCreated(payload, duplicateEventId);

        // 3. Assert
        verify(processedEventRepository, never()).save(any(ProcessedEvent.class));
    }

    @Test
    void shouldProcessAndSaveEvent_WhenEventIsNew() throws Exception {
        // 1. Arrange
        String newEventId = "event-456";
        String payload = "{\"productName\": \"Phone\", \"amount\": 800}";

        when(processedEventRepository.existsById(newEventId)).thenReturn(false);

        // 2. Act
        consumer.handleOrderCreated(payload, newEventId);

        // 3. Assert
        verify(processedEventRepository, times(1)).save(any(ProcessedEvent.class));
    }
}