package org.zirota.ticketstorm.worker.event;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

public record OrderConfirmedEvent(
        UUID orderId,
        UUID reservationId,
        UUID eventId,
        UUID ticketPoolId,
        UUID userId,
        BigDecimal amount,
        String currency,
        LocalDateTime confirmedAt
) {
}
