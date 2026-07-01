package org.zirota.orderservice.controller;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.zirota.orderservice.dto.OrderResponse;
import org.zirota.orderservice.dto.ReserveTicketRequest;
import org.zirota.orderservice.dto.ReserveTicketResponse;
import org.zirota.orderservice.service.OrderService;

import java.util.UUID;

@RestController
@RequestMapping("/orders")
public class OrderController {
    private final OrderService orderService;
    public OrderController(OrderService orderService) {
        this.orderService = orderService;
    }

    @PostMapping("/reserve")
    @ResponseStatus(HttpStatus.CREATED)
    public ReserveTicketResponse reseveTicket(@RequestHeader("X-User-Id") UUID userId,
                                              @RequestHeader("Idempotency-Key") UUID idempotencyKey,
    @Valid @RequestBody ReserveTicketRequest request) {
        return orderService.reserveTicket(userId, idempotencyKey, request);
    }

    @GetMapping("/{orderId}")
    public OrderResponse getOrder(
            @RequestHeader("X-User-Id") UUID userId,
            @PathVariable UUID orderId
    ) {
        return orderService.getOrder(userId, orderId);
    }

    @PostMapping("/{orderId}/confirm")
    public OrderResponse confirmOrder(@RequestHeader("X-User-Id") UUID userId,@PathVariable UUID orderId) {
        return orderService.confirmOrder(userId, orderId);
    }
}
