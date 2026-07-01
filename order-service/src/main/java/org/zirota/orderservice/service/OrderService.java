package org.zirota.orderservice.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.zirota.orderservice.dto.OrderResponse;
import org.zirota.orderservice.dto.ReserveTicketRequest;
import org.zirota.orderservice.dto.ReserveTicketResponse;
import org.zirota.orderservice.entity.EventEntity;
import org.zirota.orderservice.entity.OrderEntity;
import org.zirota.orderservice.entity.ReservationEntity;
import org.zirota.orderservice.entity.TicketPoolEntity;
import org.zirota.orderservice.entity.enums.EventStatus;
import org.zirota.orderservice.entity.enums.OrderStatus;
import org.zirota.orderservice.entity.enums.ReservationStatus;
import org.zirota.orderservice.event.OrderConfirmedEvent;
import org.zirota.orderservice.exception.*;
import org.zirota.orderservice.repository.EventRepository;
import org.zirota.orderservice.repository.OrderRepository;
import org.zirota.orderservice.repository.ReservationRepository;
import org.zirota.orderservice.repository.TicketPoolRepository;

import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;

@Service
public class OrderService {
    private static final int RESERVATION_TTL_MINUTES = 10;

    private final EventRepository eventRepository;
    private final TicketPoolRepository ticketPoolRepository;
    private final OrderRepository orderRepository;
    private final ReservationRepository reservationRepository;
    private final OutboxService outboxService;
    private final ReserveAdmissionControl reserveAdmissionControl;

    public OrderService(EventRepository eventRepository,
                        TicketPoolRepository ticketPoolRepository,
                        OrderRepository orderRepository, ReservationRepository reservationRepository,
                        OutboxService outboxService, ReserveAdmissionControl reserveAdmissionControl) {
        this.eventRepository = eventRepository;
        this.ticketPoolRepository = ticketPoolRepository;
        this.orderRepository = orderRepository;
        this.reservationRepository = reservationRepository;
        this.outboxService = outboxService;
        this.reserveAdmissionControl = reserveAdmissionControl;
    }

    @Transactional
    public ReserveTicketResponse reserveTicket(UUID userId, UUID idempotencyKey, ReserveTicketRequest request) {
        LocalDateTime now = LocalDateTime.now();

        Optional<OrderEntity> existingOrder = orderRepository
                .findByUserIdAndIdempotencyKey(userId, idempotencyKey);

        if (existingOrder.isPresent()) {
            OrderEntity order = existingOrder.get();

            if (!order.getEventId().equals(request.eventId())
                    || !order.getTicketPoolId().equals(request.ticketPoolId())) {
                throw new IdempotencyConflictException(
                        "Idempotency-Key was already used with different request payload"
                );
            }

            ReservationEntity reservation = reservationRepository.findById(order.getReservationId())
                    .orElseThrow(() -> new IllegalStateException(
                            "Reservation not found for order: " + order.getId()
                    ));

            return new ReserveTicketResponse(
                    order.getId(),
                    reservation.getId(),
                    order.getEventId(),
                    order.getTicketPoolId(),
                    order.getUserId(),
                    order.getStatus(),
                    reservation.getStatus(),
                    reservation.getExpiresAt()
            );
        }

        reserveAdmissionControl.checkLimit(request.eventId());

        EventEntity event = eventRepository.findById(request.eventId())
                .orElseThrow(() -> new EventNotFoundException("Event not found " + request.eventId()));

        if (event.getStatus() != EventStatus.SALE_ACTIVE) {
            throw new InvalidEventStateException("Event sale is not active");
        }

        if (now.isBefore(event.getSaleStartsAt())) {
            throw new SaleNotStartedException("Sale not started");
        }

        TicketPoolEntity ticketPool = ticketPoolRepository.findByIdForUpdate(request.ticketPoolId())
                .orElseThrow(() -> new TicketPoolNotFoundException(
                        "Ticket pool not found " + request.ticketPoolId()
                ));

        if (!ticketPool.getEventId().equals(event.getId())) {
            throw new TicketPoolNotFoundException(
                    "Ticket pool does not belong to event " + event.getId()
            );
        }

        if (ticketPool.getAvailableCapacity() <= 0) {
            throw new NoTicketsAvailableException("No tickets available");
        }

        ticketPool.setAvailableCapacity(ticketPool.getAvailableCapacity() - 1);
        ticketPool.setReservedCapacity(ticketPool.getReservedCapacity() + 1);
        ticketPoolRepository.save(ticketPool);

        ReservationEntity reservation = new ReservationEntity(
                UUID.randomUUID(),
                event.getId(),
                ticketPool.getId(),
                userId,
                ReservationStatus.ACTIVE,
                now.plusMinutes(RESERVATION_TTL_MINUTES),
                now,
                null,
                null
        );

        ReservationEntity savedReservation = reservationRepository.save(reservation);

        OrderEntity order = new OrderEntity(
                UUID.randomUUID(),
                userId,
                event.getId(),
                ticketPool.getId(),
                savedReservation.getId(),
                OrderStatus.RESERVED,
                ticketPool.getPrice(),
                ticketPool.getCurrency(),
                now,
                now
        );

        order.setIdempotencyKey(idempotencyKey);

        OrderEntity savedOrder = orderRepository.save(order);

        return new ReserveTicketResponse(
                savedOrder.getId(),
                savedReservation.getId(),
                event.getId(),
                ticketPool.getId(),
                userId,
                savedOrder.getStatus(),
                savedReservation.getStatus(),
                savedReservation.getExpiresAt()
        );
    }

    @Transactional(readOnly = true)
    public OrderResponse getOrder(UUID userId, UUID orderId) {
        OrderEntity order = orderRepository.findById(orderId)
                .orElseThrow(() -> new OrderNotFoundException("Order not found "+orderId));

        if (!order.getUserId().equals(userId)) {
            throw new OrderNotFoundException("Order not found " + orderId);
        }

        return toResponse(order);
    }

    @Transactional
    public OrderResponse confirmOrder(UUID userId, UUID orderId) {
        LocalDateTime now = LocalDateTime.now();

        OrderEntity order = orderRepository.findByIdForUpdate(orderId).orElseThrow(
                () -> new OrderNotFoundException("Order not found "+orderId));

        if (!order.getUserId().equals(userId)) {
            throw new OrderNotFoundException("Order not found " + orderId);
        }

        if (order.getStatus() == OrderStatus.CONFIRMED) {
            return toResponse(order);
        }

        if (order.getStatus() != OrderStatus.RESERVED) {
            throw new InvalidEventStateException("Only Reserved orders can be confirmed");
        }

        ReservationEntity reservation = reservationRepository.findById(order.getReservationId())
                .orElseThrow(() -> new IllegalStateException("Reservation not found " + order.getReservationId()));

        if (reservation.getStatus() != ReservationStatus.ACTIVE) {
            throw new InvalidEventStateException("Only Active reservation can be confirmed");
        }
        if (now.isAfter(reservation.getExpiresAt())) {
            throw new InvalidEventStateException("Reservation expired");
        }

        TicketPoolEntity ticketPool = ticketPoolRepository.findByIdForUpdate(order.getTicketPoolId()).orElseThrow(
                () -> new TicketPoolNotFoundException("ticket pool not found " + order.getTicketPoolId()));

        ticketPool.setReservedCapacity(ticketPool.getReservedCapacity() - 1);
        ticketPool.setSoldCapacity(ticketPool.getSoldCapacity() + 1);

        reservation.setStatus(ReservationStatus.CONFIRMED);
        reservation.setConfirmedAt(now);

        order.setStatus(OrderStatus.CONFIRMED);
        order.setUpdatedAt(now);

        outboxService.createOrderConfirmedEvent(
                new OrderConfirmedEvent(
                        order.getId(),
                        reservation.getId(),
                        order.getEventId(),
                        order.getTicketPoolId(),
                        order.getUserId(),
                        order.getAmount(),
                        order.getCurrency(),
                        now
                        ));

        return toResponse(order);
    }

    private OrderResponse toResponse(OrderEntity order) {
        return new OrderResponse(
                order.getId(),
                order.getUserId(),
                order.getEventId(),
                order.getTicketPoolId(),
                order.getReservationId(),
                order.getStatus(),
                order.getAmount(),
                order.getCurrency(),
                order.getCreatedAt(),
                order.getUpdatedAt()
        );


    }
}
