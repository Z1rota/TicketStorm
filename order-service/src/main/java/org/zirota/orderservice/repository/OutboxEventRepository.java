package org.zirota.orderservice.repository;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.zirota.orderservice.entity.OutboxEventEntity;
import org.zirota.orderservice.entity.enums.OutboxEventStatus;

import java.util.List;
import java.util.UUID;

public interface OutboxEventRepository extends JpaRepository<OutboxEventEntity, UUID> {

    long countByAggregateIdAndEventType(UUID aggregateId, String eventType);
    long countByStatus(OutboxEventStatus status);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    List<OutboxEventEntity> findTop50ByStatusOrderByCreatedAtAsc(OutboxEventStatus status);
}
