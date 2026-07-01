package org.zirota.orderservice.repository;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.zirota.orderservice.entity.ReservationEntity;
import org.zirota.orderservice.entity.enums.ReservationStatus;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

public interface ReservationRepository extends JpaRepository<ReservationEntity, UUID> {

    long countByTicketPoolId(UUID ticketPoolId);

    long countByTicketPoolIdAndStatus(UUID ticketPoolId, ReservationStatus status);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            select r from ReservationEntity r
            where r.status = :status
            and r.expiresAt <= :now
            """)
    List<ReservationEntity> findExpiredReservationsForUpdate(@Param("status") ReservationStatus status
    ,@Param("now") LocalDateTime now);
}
