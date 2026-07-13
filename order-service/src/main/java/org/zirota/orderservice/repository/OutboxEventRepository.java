package org.zirota.orderservice.repository;

import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.zirota.orderservice.entity.OutboxEventEntity;
import org.zirota.orderservice.entity.enums.OutboxEventStatus;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

public interface OutboxEventRepository extends JpaRepository<OutboxEventEntity, UUID> {

    long countByAggregateIdAndEventType(UUID aggregateId, String eventType);
    long countByStatus(OutboxEventStatus status);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
select event from OutboxEventEntity event
 where (event.status = :newStatus or (
 event.status = :failedStatus
 and event.nextAttemptAt <= :now
 ) ) and event.attemptCount < :maxAttempts
 order by event.createdAt asc
""")
    List<OutboxEventEntity> findReadyForPublishing(
            @Param("newStatus") OutboxEventStatus newStatus,
            @Param("failedStatus") OutboxEventStatus failedStatus,
            @Param("now") LocalDateTime now,
            @Param("maxAttempts") int maxAttempts,
            Pageable pageable
    );
}
