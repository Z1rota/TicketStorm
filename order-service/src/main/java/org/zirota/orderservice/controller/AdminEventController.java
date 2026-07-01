package org.zirota.orderservice.controller;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.zirota.orderservice.dto.CreateEventRequest;
import org.zirota.orderservice.dto.EventResponse;
import org.zirota.orderservice.service.EventService;

import java.util.UUID;

@RestController
@RequestMapping("/admin/events")
public class AdminEventController {

    private final EventService eventService;
    public AdminEventController(EventService eventService) {
        this.eventService = eventService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public EventResponse createEvent(@Valid @RequestBody CreateEventRequest request) {
        return eventService.createEvent(request);
    }

    @PostMapping("/{eventId}/activate-sale")
    public EventResponse activateSaleEvent(@PathVariable("eventId") UUID eventId) {
        return eventService.activateSale(eventId);
    }
}
