package org.zirota.orderservice.entity;


import jakarta.persistence.*;
import org.zirota.orderservice.entity.enums.ReservationStatus;

import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name="reservations")
public class ReservationEntity {

    @Id
    @Column(name="id",nullable = false)
    private UUID id;

    @Column(name="event_id",nullable = false)
    private UUID eventId;

    @Column(name="ticket_pool_id",nullable = false)
    private UUID ticketPoolId;

    @Column(name="user_id",nullable = false)
    private UUID userId;

    @Enumerated(EnumType.STRING)
    @Column(name="status",nullable = false)
    private ReservationStatus status;

    @Column(name = "expires_at", nullable = false)
    private LocalDateTime expiresAt;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @Column(name = "confirmed_at")
    private LocalDateTime confirmedAt;

    @Column(name = "cancelled_at")
    private LocalDateTime cancelledAt;

    protected ReservationEntity() {}

    public ReservationEntity(UUID id, UUID eventId, UUID ticketPoolId, UUID userId,
                             ReservationStatus status, LocalDateTime expiresAt,
                             LocalDateTime createdAt, LocalDateTime confirmedAt,
                             LocalDateTime cancelledAt) {
        this.id = id;
        this.eventId = eventId;
        this.ticketPoolId = ticketPoolId;
        this.userId = userId;
        this.status = status;
        this.expiresAt = expiresAt;
        this.createdAt = createdAt;
        this.confirmedAt = confirmedAt;
        this.cancelledAt = cancelledAt;
    }

    public UUID getId() {
        return id;
    }

    public void setId(UUID id) {
        this.id = id;
    }

    public UUID getEventId() {
        return eventId;
    }

    public void setEventId(UUID eventId) {
        this.eventId = eventId;
    }

    public UUID getTicketPoolId() {
        return ticketPoolId;
    }

    public void setTicketPoolId(UUID ticketPoolId) {
        this.ticketPoolId = ticketPoolId;
    }

    public UUID getUserId() {
        return userId;
    }

    public void setUserId(UUID userId) {
        this.userId = userId;
    }

    public ReservationStatus getStatus() {
        return status;
    }

    public void setStatus(ReservationStatus status) {
        this.status = status;
    }

    public LocalDateTime getExpiresAt() {
        return expiresAt;
    }

    public void setExpiresAt(LocalDateTime expiresAt) {
        this.expiresAt = expiresAt;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public LocalDateTime getConfirmedAt() {
        return confirmedAt;
    }

    public void setConfirmedAt(LocalDateTime confirmedAt) {
        this.confirmedAt = confirmedAt;
    }

    public LocalDateTime getCancelledAt() {
        return cancelledAt;
    }

    public void setCancelledAt(LocalDateTime cancelledAt) {
        this.cancelledAt = cancelledAt;
    }
}
