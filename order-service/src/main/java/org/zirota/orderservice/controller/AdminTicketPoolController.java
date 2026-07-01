package org.zirota.orderservice.controller;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.zirota.orderservice.dto.CreateTicketPoolRequest;
import org.zirota.orderservice.dto.TicketPoolResponse;
import org.zirota.orderservice.service.TicketPoolService;

import java.util.UUID;

@RestController
@RequestMapping("/admin/events/{eventId}/ticket-pools")
public class AdminTicketPoolController {
    private final TicketPoolService ticketPoolService;
    public AdminTicketPoolController(final TicketPoolService ticketPoolService) {
        this.ticketPoolService = ticketPoolService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public TicketPoolResponse createTicketPool(@PathVariable UUID eventId,
                                               @Valid @RequestBody CreateTicketPoolRequest request) {
        return ticketPoolService.createTicketPool(eventId, request);
    }
}
