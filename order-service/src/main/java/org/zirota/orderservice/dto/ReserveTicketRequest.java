package org.zirota.orderservice.dto;

import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public record ReserveTicketRequest(
        @NotNull UUID eventId,
        @NotNull UUID ticketPoolId
        ) {
}
