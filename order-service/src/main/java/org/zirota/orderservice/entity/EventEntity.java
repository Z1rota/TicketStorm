package org.zirota.orderservice.entity;

import jakarta.persistence.*;
import org.zirota.orderservice.entity.enums.EventStatus;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name="events")
public class EventEntity {
    @Id
    @Column(name="id",nullable = false)
    private UUID id;
    @Column(name="title",nullable = false)
    private String title;

    @Column(name="city",nullable = false)
    private String city;

    @Column(name="venue",nullable = false)
    private String venue;

    @Column(name="starts_at",nullable = false)
    private LocalDateTime startsAt;

    @Column(name="sale_starts_at",nullable = false)
    private LocalDateTime saleStartsAt;

    @Enumerated(EnumType.STRING)
    @Column(name="status",nullable = false)
    private EventStatus status;

    @Column(name="created_at",nullable = false)
    private LocalDateTime createdAt;

    protected EventEntity() {}

    public EventEntity(UUID id, String title, String city, String venue, LocalDateTime startsAt,
                       LocalDateTime saleStartsAt, EventStatus status, LocalDateTime createdAt) {
        this.id = id;
        this.title = title;
        this.city = city;
        this.venue = venue;
        this.startsAt = startsAt;
        this.saleStartsAt = saleStartsAt;
        this.status = status;
        this.createdAt = createdAt;
    }

    public UUID getId() {
        return id;
    }

    public void setId(UUID id) {
        this.id = id;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getCity() {
        return city;
    }

    public void setCity(String city) {
        this.city = city;
    }

    public String getVenue() {
        return venue;
    }

    public void setVenue(String venue) {
        this.venue = venue;
    }

    public LocalDateTime getStartsAt() {
        return startsAt;
    }

    public void setStartsAt(LocalDateTime startsAt) {
        this.startsAt = startsAt;
    }

    public EventStatus getStatus() {
        return status;
    }

    public void setStatus(EventStatus status) {
        this.status = status;
    }

    public LocalDateTime getSaleStartsAt() {
        return saleStartsAt;
    }

    public void setSaleStartsAt(LocalDateTime saleStartsAt) {
        this.saleStartsAt = saleStartsAt;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
}
