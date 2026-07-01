package org.zirota.orderservice.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.zirota.orderservice.dto.CreateTicketPoolRequest;
import org.zirota.orderservice.dto.TicketPoolResponse;
import org.zirota.orderservice.entity.EventEntity;
import org.zirota.orderservice.entity.TicketPoolEntity;
import org.zirota.orderservice.entity.enums.EventStatus;
import org.zirota.orderservice.exception.EventNotFoundException;
import org.zirota.orderservice.exception.InvalidEventStateException;
import org.zirota.orderservice.repository.EventRepository;
import org.zirota.orderservice.repository.TicketPoolRepository;

import java.time.LocalDateTime;
import java.util.UUID;

@Service
public class TicketPoolService {

    private final EventRepository eventRepository;
    private final TicketPoolRepository ticketPoolRepository;
    public TicketPoolService(EventRepository eventRepository, TicketPoolRepository ticketPoolRepository) {
        this.eventRepository = eventRepository;
        this.ticketPoolRepository = ticketPoolRepository;
    }

    @Transactional
    public TicketPoolResponse createTicketPool(UUID eventId, CreateTicketPoolRequest request) {
        EventEntity event = eventRepository.findById(eventId)
                .orElseThrow(() -> new EventNotFoundException("Event not found "+eventId));

        if (event.getStatus() != EventStatus.DRAFT) {
            throw new InvalidEventStateException("Ticket Pools can't be created for not DRAFT events");
        }

        TicketPoolEntity ticketPool = new TicketPoolEntity(
                UUID.randomUUID(),
                eventId,
                request.name(),
                request.price(),
                request.currency(),
                request.totalCapacity(),
                request.totalCapacity(),
                0,
                0,
                LocalDateTime.now()
        );

        TicketPoolEntity savedTicketPool = ticketPoolRepository.save(ticketPool);

        return toResponse(savedTicketPool);
    }

    private TicketPoolResponse toResponse(TicketPoolEntity ticketPool) {
        return new TicketPoolResponse(
                ticketPool.getId(),
                ticketPool.getEventId(),
                ticketPool.getName(),
                ticketPool.getPrice(),
                ticketPool.getCurrency(),
                ticketPool.getTotalCapacity(),
                ticketPool.getAvailableCapacity(),
                ticketPool.getReservedCapacity(),
                ticketPool.getSoldCapacity(),
                ticketPool.getCreatedAt()
        );
    }
}
