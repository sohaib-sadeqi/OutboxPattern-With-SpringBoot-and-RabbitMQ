package com.example.outbox_pattern.service;

import com.example.outbox_pattern.entity.OutboxStatus;
import com.example.outbox_pattern.config.RabbitMQConfig;
import com.example.outbox_pattern.entity.OutboxEvent;
import com.example.outbox_pattern.repository.OutboxRepository;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.slf4j.LoggerFactory;
import org.slf4j.Logger;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import java.time.LocalDateTime;
import java.util.List;


@Service
public class OutboxPublisher {
    private static final Logger log = LoggerFactory.getLogger(OutboxPublisher.class);
    private final OutboxRepository outboxRepository;
    private final RabbitTemplate rabbitTemplate;

    private static final int MAX_RETRIES = 3;
    
    public OutboxPublisher(OutboxRepository outboxRepository, RabbitTemplate rabbitTemplate) {
        this.outboxRepository = outboxRepository;
        this.rabbitTemplate = rabbitTemplate;
    }

    @Scheduled(fixedDelay = 5000)
    public void publishPendingEvents() {
        List<OutboxEvent> pendingEvents = outboxRepository.findByStatus(OutboxStatus.PENDING);
        
        if (pendingEvents.isEmpty()) {
            log.info("No pending outbox events to publish. time: {}.", LocalDateTime.now().toString());
            return;
        }

        log.info("Found {} pending outbox events. Publishing...", pendingEvents.size());

        for (OutboxEvent event : pendingEvents) {
            try {
                // Order matters:
                // 1. send to RabbitMQ
                // 2. change the event status to SENT
                // * RabbitMQ cannot Rollback like Databases; That's why we don't use @Transactional
                rabbitTemplate.convertAndSend(
                    RabbitMQConfig.ORDER_EXCHANGE,
                    RabbitMQConfig.ROUTING_KEY,
                    event.getPayload(),
                    message -> {
                        message.getMessageProperties().setHeader("X-Event-Id", event.getId().toString());
                        return message;
                    }
                );
                event.setStatus(OutboxStatus.SENT);

                log.info("Outbox event published successfully with ID: {}", event.getId());
            } catch (Exception e) {
                int newRetryCount = event.getRetryCount() + 1;
                event.setRetryCount(newRetryCount);

                if (newRetryCount >= MAX_RETRIES) {
                    event.setStatus(OutboxStatus.FAILED);
                    log.error("Event {} failed after {} retries.", event.getId(), MAX_RETRIES, e);
                } else {
                    log.warn("Failed to publish event {}. Retry {}/{}", event.getId(), newRetryCount, MAX_RETRIES);
                }
            }
            outboxRepository.save(event);
        }
    }
}
