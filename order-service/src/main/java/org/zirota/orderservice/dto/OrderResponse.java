package org.zirota.orderservice.dto;

import org.zirota.orderservice.entity.enums.OrderStatus;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

public record OrderResponse(
        UUID id,
        UUID userId,
        UUID eventId,
        UUID ticketPoolId,
        UUID reservationId,
        OrderStatus status,
        BigDecimal amount,
        String currency,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
}
