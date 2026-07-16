package org.zirota.ticketstorm.worker.repository;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import org.zirota.ticketstorm.worker.event.OrderConfirmedEvent;

import java.time.LocalDateTime;
import java.util.UUID;

@Repository
public class TicketDeliveryRepository {

    private final JdbcTemplate jdbcTemplate;

    public TicketDeliveryRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public boolean tryCreate(
            OrderConfirmedEvent event,
            LocalDateTime createdAt
    ) {
        int insertedRows = jdbcTemplate.update(
                """
                INSERT INTO ticket_deliveries (
                    id,
                    order_id,
                    user_id,
                    event_id,
                    status,
                    created_at,
                    processed_at
                )
                VALUES (?, ?, ?, ?, 'PROCESSING', ?, NULL)
                ON CONFLICT (order_id) DO NOTHING
                """,
                UUID.randomUUID(),
                event.orderId(),
                event.userId(),
                event.eventId(),
                createdAt
        );

        return insertedRows == 1;
    }

    public void markProcessed(
            UUID orderId,
            LocalDateTime processedAt
    ) {
        int updatedRows = jdbcTemplate.update(
                """
                UPDATE ticket_deliveries
                SET status = 'PROCESSED',
                    processed_at = ?
                WHERE order_id = ?
                """,
                processedAt,
                orderId
        );

        if (updatedRows != 1) {
            throw new IllegalStateException(
                    "Ticket delivery was not found for orderId=" + orderId
            );
        }
    }
}