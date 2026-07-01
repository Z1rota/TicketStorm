package org.zirota.orderservice.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDateTime;

public record CreateEventRequest(
        @NotBlank String title,
        @NotBlank String city,
        @NotBlank String venue,
        @NotNull LocalDateTime startsAt,
        @NotNull LocalDateTime saleStartsAt
        ) {
}
