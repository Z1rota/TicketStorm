package org.zirota.orderservice.service;

import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.zirota.orderservice.entity.OutboxEventEntity;
import org.zirota.orderservice.entity.enums.OutboxEventStatus;
import org.zirota.orderservice.repository.OutboxEventRepository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.TimeUnit;

@Service
public class OutboxPublisherService {

    private static final String ORDER_CONFIRMED_TOPIC = "order.confirmed";

    private final OutboxEventRepository outboxEventRepository;
    private final KafkaTemplate<String, String> kafkaTemplate;

    public OutboxPublisherService(OutboxEventRepository outboxEventRepository,
                                  KafkaTemplate<String, String> kafkaTemplate) {
        this.outboxEventRepository = outboxEventRepository;
        this.kafkaTemplate = kafkaTemplate;
    }

    @Transactional
    public int publishNewEvents() {
        List<OutboxEventEntity> events = outboxEventRepository.
                findTop50ByStatusOrderByCreatedAtAsc(OutboxEventStatus.NEW);
        for (OutboxEventEntity event : events) {
            publish(event);

            event.setStatus(OutboxEventStatus.PUBLISHED);
            event.setPublishedAt(LocalDateTime.now());
        }
        return events.size();
    }

    private void publish(OutboxEventEntity event) {
        try {
            kafkaTemplate.send(
                    ORDER_CONFIRMED_TOPIC,
                    event.getAggregateType().toString(),
                    event.getPayload()
            ).get(5, TimeUnit.SECONDS);
        } catch (Exception e) {
            event.setStatus(OutboxEventStatus.FAILED);
            throw new IllegalStateException("failed to publish event " + event.getId(),e);
        }
    }
}
