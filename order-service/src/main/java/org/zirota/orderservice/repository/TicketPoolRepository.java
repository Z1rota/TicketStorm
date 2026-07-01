package org.zirota.orderservice.repository;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.zirota.orderservice.entity.TicketPoolEntity;

import java.util.Optional;
import java.util.UUID;

public interface TicketPoolRepository extends JpaRepository<TicketPoolEntity, UUID> {

    boolean existsByEventId(UUID eventId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select tp from TicketPoolEntity tp where tp.id = :id")
    Optional<TicketPoolEntity> findByIdForUpdate(@Param("id") UUID id);
}
