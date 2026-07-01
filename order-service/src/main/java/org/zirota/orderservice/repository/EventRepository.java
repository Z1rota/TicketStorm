package org.zirota.orderservice.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.zirota.orderservice.entity.EventEntity;

import java.util.UUID;

public interface EventRepository extends JpaRepository<EventEntity, UUID> {
}
