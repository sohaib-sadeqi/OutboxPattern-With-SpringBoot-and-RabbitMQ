package com.example.outbox_pattern.consumer;

import org.slf4j.LoggerFactory;

import java.time.LocalDateTime;

import org.slf4j.Logger;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.stereotype.Service;

import com.example.outbox_pattern.config.RabbitMQConfig;
import com.example.outbox_pattern.entity.ProcessedEvent;
import com.example.outbox_pattern.repository.ProcessedEventRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import jakarta.transaction.Transactional;

@Service
public class OrderEventConsumer {
    private static final Logger log = LoggerFactory.getLogger(OrderEventConsumer.class);
    private final ProcessedEventRepository processedEventRepository;
    private final ObjectMapper objectMapper;

    public OrderEventConsumer(ProcessedEventRepository processedEventRepository, 
                              ObjectMapper objectMapper) {
        this.processedEventRepository = processedEventRepository;
        this.objectMapper = objectMapper;
    }

    @Transactional
    @RabbitListener(queues = RabbitMQConfig.QUEUE_NAME)
    public void handleOrderCreated(String payload, @Header("X-Event-Id") String eventId) {
        log.info("Received event with ID: {}", eventId);

        if (processedEventRepository.existsById(eventId)) {
            log.info("Duplicate event detected! Skipping event ID: {}", eventId);
            return;
        }

        try {
            JsonNode orderJson = objectMapper.readTree(payload);

            log.info("Processing order & sending confirmation email for payload: {}", orderJson.toString());

            processedEventRepository.save(new ProcessedEvent(eventId, LocalDateTime.now()));
            log.info("Event ID: {} processed and saved successfully.", eventId);

        } catch (Exception e) {
            log.error("Failed to process event ID: {}. Reason: {}", eventId, e.getMessage());
            throw new RuntimeException("Error processing order event", e);
        }
    }
}
