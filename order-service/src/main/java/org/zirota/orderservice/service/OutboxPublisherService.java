package org.zirota.orderservice.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.PageRequest;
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

    private static final Logger log =
            LoggerFactory.getLogger(OutboxPublisherService.class);

    private static final String ORDER_CONFIRMED_TOPIC = "order.confirmed";
    private static final int MAX_ERROR_LENGTH = 2000;

    private final OutboxEventRepository outboxEventRepository;
    private final KafkaTemplate<String, String> kafkaTemplate;
    private final int maxAttempts;
    private final long retryDelaySeconds;
    private final int batchSize;

    public OutboxPublisherService(
            OutboxEventRepository outboxEventRepository,
            KafkaTemplate<String, String> kafkaTemplate,
            @Value("${ticketstorm.outbox-publisher.max-attempts:5}")
            int maxAttempts,
            @Value("${ticketstorm.outbox-publisher.retry-delay-seconds:10}")
            long retryDelaySeconds,
            @Value("${ticketstorm.outbox-publisher.batch-size:50}")
            int batchSize
    ) {
        this.outboxEventRepository = outboxEventRepository;
        this.kafkaTemplate = kafkaTemplate;
        this.maxAttempts = maxAttempts;
        this.retryDelaySeconds = retryDelaySeconds;
        this.batchSize = batchSize;
    }

    @Transactional
    public int publishReadyEvents() {
        LocalDateTime now = LocalDateTime.now();

        List<OutboxEventEntity> events =
                outboxEventRepository.findReadyForPublishing(
                        OutboxEventStatus.NEW,
                        OutboxEventStatus.FAILED,
                        now,
                        maxAttempts,
                        PageRequest.of(0, batchSize)
                );

        int publishedEvents = 0;

        for (OutboxEventEntity event : events) {
            if (publishEvent(event, now)) {
                publishedEvents++;
            }
        }

        return publishedEvents;
    }

    private boolean publishEvent(
            OutboxEventEntity event,
            LocalDateTime attemptTime
    ) {
        int attemptCount = event.getAttemptCount() + 1;
        event.setAttemptCount(attemptCount);

        try {
            kafkaTemplate.send(
                    ORDER_CONFIRMED_TOPIC,
                    event.getAggregateId().toString(),
                    event.getPayload()
            ).get(15, TimeUnit.SECONDS);

            event.setStatus(OutboxEventStatus.PUBLISHED);
            event.setPublishedAt(attemptTime);
            event.setNextAttemptAt(null);
            event.setLastError(null);

            log.info(
                    "Outbox event {} published on attempt {}",
                    event.getId(),
                    attemptCount
            );

            return true;
        } catch (Exception exception) {
            event.setStatus(OutboxEventStatus.FAILED);
            event.setLastError(extractErrorMessage(exception));

            if (attemptCount < maxAttempts) {
                long delay = calculateRetryDelay(attemptCount);
                event.setNextAttemptAt(attemptTime.plusSeconds(delay));

                log.warn(
                        "Failed to publish outbox event {} on attempt {}: {}",
                        event.getId(),
                        attemptCount,
                        extractErrorMessage(exception)
                );

                log.debug(
                        "Full outbox publishing exception for event {}",
                        event.getId(),
                        exception
                );
            } else {
                event.setNextAttemptAt(null);

                log.error(
                        "Outbox event {} exhausted all {} publishing attempts",
                        event.getId(),
                        maxAttempts,
                        exception
                );
            }

            return false;
        }
    }

    private long calculateRetryDelay(int attemptCount) {
        long multiplier = 1L << Math.min(attemptCount - 1, 10);
        return retryDelaySeconds * multiplier;
    }

    private String extractErrorMessage(Exception exception) {
        Throwable cause = exception;

        while (cause.getCause() != null) {
            cause = cause.getCause();
        }

        String message = cause.getClass().getSimpleName()
                + ": "
                + cause.getMessage();

        if (message.length() <= MAX_ERROR_LENGTH) {
            return message;
        }

        return message.substring(0, MAX_ERROR_LENGTH);
    }
}