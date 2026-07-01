package org.zirota.orderservice.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "ticket_pools")
public class TicketPoolEntity {

    @Id
    @Column(name = "id", nullable = false)
    private UUID id;

    @Column(name = "event_id", nullable = false)
    private UUID eventId;

    @Column(name = "name", nullable = false)
    private String name;

    @Column(name = "price", nullable = false, precision = 12, scale = 2)
    private BigDecimal price;

    @Column(name = "currency", nullable = false, length = 3)
    private String currency;

    @Column(name = "total_capacity", nullable = false)
    private Integer totalCapacity;

    @Column(name = "available_capacity", nullable = false)
    private Integer availableCapacity;

    @Column(name = "reserved_capacity", nullable = false)
    private Integer reservedCapacity;

    @Column(name = "sold_capacity", nullable = false)
    private Integer soldCapacity;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    protected TicketPoolEntity() {
    }

    public TicketPoolEntity(UUID id, UUID eventId, String name, BigDecimal price,
                            String currency, Integer totalCapacity,
                            Integer availableCapacity, Integer reservedCapacity,
                            Integer soldCapacity, LocalDateTime createdAt) {
        this.id = id;
        this.eventId = eventId;
        this.name = name;
        this.price = price;
        this.currency = currency;
        this.totalCapacity = totalCapacity;
        this.availableCapacity = availableCapacity;
        this.reservedCapacity = reservedCapacity;
        this.soldCapacity = soldCapacity;
        this.createdAt = createdAt;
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

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public BigDecimal getPrice() {
        return price;
    }

    public void setPrice(BigDecimal price) {
        this.price = price;
    }

    public String getCurrency() {
        return currency;
    }

    public void setCurrency(String currency) {
        this.currency = currency;
    }

    public Integer getTotalCapacity() {
        return totalCapacity;
    }

    public void setTotalCapacity(Integer totalCapacity) {
        this.totalCapacity = totalCapacity;
    }

    public Integer getAvailableCapacity() {
        return availableCapacity;
    }

    public void setAvailableCapacity(Integer availableCapacity) {
        this.availableCapacity = availableCapacity;
    }

    public Integer getReservedCapacity() {
        return reservedCapacity;
    }

    public void setReservedCapacity(Integer reservedCapacity) {
        this.reservedCapacity = reservedCapacity;
    }

    public Integer getSoldCapacity() {
        return soldCapacity;
    }

    public void setSoldCapacity(Integer soldCapacity) {
        this.soldCapacity = soldCapacity;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
}