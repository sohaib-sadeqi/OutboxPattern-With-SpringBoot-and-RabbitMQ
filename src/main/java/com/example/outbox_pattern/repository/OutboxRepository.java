package com.example.outbox_pattern.repository;

import com.example.outbox_pattern.entity.OutboxEvent;
import com.example.outbox_pattern.entity.OutboxStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

public interface OutboxRepository extends JpaRepository<OutboxEvent, UUID> {

    List<OutboxEvent> findByStatus(OutboxStatus status);

    @Modifying
    @Transactional
    @Query("DELETE FROM OutboxEvent e WHERE e.status = :status AND e.createdAt < :cutoffDate")
    int deleteByStatusAndCreatedAtBefore(
        @Param("status") OutboxStatus status,
        @Param("cutoffDate") LocalDateTime cutoffDate
    );
}