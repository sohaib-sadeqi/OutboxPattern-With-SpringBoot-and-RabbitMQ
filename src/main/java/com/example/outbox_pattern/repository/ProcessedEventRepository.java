package com.example.outbox_pattern.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import com.example.outbox_pattern.entity.ProcessedEvent;

public interface ProcessedEventRepository extends JpaRepository<ProcessedEvent, String> {
    
}
