package org.zirota.orderservice.dto;

import org.zirota.orderservice.entity.enums.OrderStatus;
import org.zirota.orderservice.entity.enums.ReservationStatus;

import java.time.LocalDateTime;
import java.util.UUID;

public record ReserveTicketResponse(
        UUID orderId,
        UUID reservationId,
        UUID eventId,
        UUID ticketPoolId,
        UUID userId,
        OrderStatus orderStatus,
        ReservationStatus reservationStatus,
        LocalDateTime expiresAt
) {
}
