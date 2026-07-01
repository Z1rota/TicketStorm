package org.zirota.orderservice.service;

import tools.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Service;
import org.zirota.orderservice.entity.OutboxEventEntity;
import org.zirota.orderservice.entity.enums.OutboxEventStatus;
import org.zirota.orderservice.event.OrderConfirmedEvent;
import org.zirota.orderservice.repository.OutboxEventRepository;

import java.time.LocalDateTime;
import java.util.UUID;


@Service
public class OutboxService {

    private static final String AGGREGATE_TYPE_ORDER = "ORDER";
    private static final String EVENT_TYPE_ORDER_CONFIRMED = "ORDER_CONFIRMED";

    private final OutboxEventRepository outboxEventRepository;

    private final ObjectMapper objectMapper;

    public OutboxService(OutboxEventRepository outboxEventRepository, ObjectMapper objectMapper) {
        this.outboxEventRepository = outboxEventRepository;
        this.objectMapper = objectMapper;
    }

    public void createOrderConfirmedEvent(OrderConfirmedEvent event) {
        String payload = toJson(event);

        OutboxEventEntity entity = new OutboxEventEntity(
                UUID.randomUUID(),
                AGGREGATE_TYPE_ORDER,
                event.orderId(),
                EVENT_TYPE_ORDER_CONFIRMED,
                payload,
                OutboxEventStatus.NEW,
                LocalDateTime.now(),
                null
        );
        outboxEventRepository.save(entity);
    }


    private String toJson(Object object) {
        try {
            return objectMapper.writeValueAsString(object);
        } catch (RuntimeException  exception) {
            throw new IllegalStateException("Failed to serialize outbox event payload", exception);
        }
    }
}

