package org.zirota.orderservice.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

public record TicketPoolResponse(
        UUID id,
        UUID eventId,
        String name,
        BigDecimal price,
        String currency,
        Integer totalCapacity,
        Integer availableCapacity,
        Integer reservedCapacity,
        Integer soldCapacity,
        LocalDateTime createdAt
) {
}
