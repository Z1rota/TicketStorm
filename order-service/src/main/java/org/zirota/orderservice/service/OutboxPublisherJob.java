package org.zirota.orderservice.service;


import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(
        name = "ticketstorm.outbox-publisher.enabled",
        havingValue = "true",
        matchIfMissing = false
)
public class OutboxPublisherJob {

    private final OutboxPublisherService outboxPublisherService;
    public OutboxPublisherJob(OutboxPublisherService outboxPublisherService) {
        this.outboxPublisherService = outboxPublisherService;
    }
    @Scheduled(fixedDelayString = "${ticketstorm.outbox-publisher.fixed-delay-ms:5000}")
    public void publishOutboxEvents() {
        outboxPublisherService.publishReadyEvents();
    }
}
