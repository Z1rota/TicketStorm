package org.zirota.orderservice.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.math.BigDecimal;

public record CreateTicketPoolRequest(
        @NotBlank String name,
        @NotNull @Positive BigDecimal price,
        @NotBlank String currency,
        @NotNull @Positive Integer totalCapacity
) {
}
