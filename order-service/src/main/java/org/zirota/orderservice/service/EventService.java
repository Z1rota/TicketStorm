package org.zirota.orderservice.service;

import com.sun.jdi.request.EventRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.zirota.orderservice.dto.CreateEventRequest;
import org.zirota.orderservice.dto.EventResponse;
import org.zirota.orderservice.entity.EventEntity;
import org.zirota.orderservice.entity.enums.EventStatus;
import org.zirota.orderservice.exception.EventNotFoundException;
import org.zirota.orderservice.exception.InvalidEventStateException;
import org.zirota.orderservice.repository.EventRepository;
import org.zirota.orderservice.repository.TicketPoolRepository;

import java.time.LocalDateTime;
import java.util.UUID;

@Service
public class EventService {
    private final EventRepository eventRepository;
    private final TicketPoolRepository ticketPoolRepository;
    public EventService(EventRepository eventRepository, TicketPoolRepository ticketPoolRepository) {
        this.eventRepository = eventRepository;
        this.ticketPoolRepository = ticketPoolRepository;
    }

    @Transactional
    public EventResponse createEvent(CreateEventRequest request) {
        EventEntity eventEntity = new EventEntity(
                UUID.randomUUID(),
                request.title(),
                request.city(),
                request.venue(),
                request.startsAt(),
                request.saleStartsAt(),
                EventStatus.DRAFT,
                LocalDateTime.now()
                );
        EventEntity savedEventEntity = eventRepository.save(eventEntity);
        return toResponse(savedEventEntity);
    }

    @Transactional
    public EventResponse activateSale(UUID eventId) {
        EventEntity event = eventRepository.findById(eventId).orElseThrow(() ->
                new EventNotFoundException("event not found "+eventId));
        if (event.getStatus() != EventStatus.DRAFT) {
            throw new InvalidEventStateException("You can't start sales on not DRAFTED event");
        }

        boolean hasTicketPools = ticketPoolRepository.existsByEventId(eventId);

        if (!hasTicketPools) {
            throw new InvalidEventStateException("Event must have at least one ticket pool before sale activation");
        }

        event.setStatus(EventStatus.SALE_ACTIVE);
        EventEntity updatedEventEntity = eventRepository.save(event);
        return toResponse(updatedEventEntity);

    }

    private EventResponse toResponse(EventEntity event) {
        return new EventResponse(
                event.getId(),
                event.getTitle(),
                event.getCity(),
                event.getVenue(),
                event.getStartsAt(),
                event.getSaleStartsAt(),
                event.getStatus(),
                event.getCreatedAt()
        );
    }
}
