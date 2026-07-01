package org.zirota.orderservice.dto;

import org.zirota.orderservice.entity.enums.EventStatus;

import java.time.LocalDateTime;
import java.util.UUID;

public record EventResponse(
        UUID id,
        String title,
        String city,
        String venue,
        LocalDateTime startsAt,
        LocalDateTime saleStartsAt,
        EventStatus status,
        LocalDateTime createdAt
) {
}
