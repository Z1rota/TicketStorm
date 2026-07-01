package org.zirota.orderservice.repository;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.zirota.orderservice.entity.OrderEntity;

import java.util.Optional;
import java.util.UUID;

public interface OrderRepository extends JpaRepository<OrderEntity, UUID> {

    long countByTicketPoolId(UUID ticketPoolId);

    Optional<OrderEntity> findByUserIdAndIdempotencyKey(UUID userId, UUID idempotencyKey);

    long countByUserIdAndIdempotencyKey(UUID userId, UUID idempotencyKey);

    Optional<OrderEntity> findByReservationId(UUID reservationId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select o from OrderEntity o where o.id = :id")
    Optional<OrderEntity> findByIdForUpdate(@Param("id") UUID id);
}
