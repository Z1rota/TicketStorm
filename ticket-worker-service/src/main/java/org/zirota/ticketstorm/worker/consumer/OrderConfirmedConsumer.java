package org.zirota.ticketstorm.worker.consumer;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import org.zirota.ticketstorm.worker.event.OrderConfirmedEvent;
import org.zirota.ticketstorm.worker.service.TicketDeliveryService;
import tools.jackson.databind.ObjectMapper;

@Component
public class OrderConfirmedConsumer {

    private static final Logger log =
            LoggerFactory.getLogger(OrderConfirmedConsumer.class);

    private final ObjectMapper objectMapper;
    private final TicketDeliveryService ticketDeliveryService;

    public OrderConfirmedConsumer(
            ObjectMapper objectMapper,
            TicketDeliveryService ticketDeliveryService
    ) {
        this.objectMapper = objectMapper;
        this.ticketDeliveryService = ticketDeliveryService;
    }

    @KafkaListener(
            topics = "order.confirmed",
            groupId = "ticket-worker-service"
    )
    public void consume(String payload) {
        log.info("Received ORDER_CONFIRMED event: {}", payload);

        OrderConfirmedEvent event = parseEvent(payload);

        ticketDeliveryService.process(event);
    }

    private OrderConfirmedEvent parseEvent(String payload) {
        try {
            return objectMapper.readValue(
                    payload,
                    OrderConfirmedEvent.class
            );
        } catch (Exception exception) {
            throw new IllegalArgumentException(
                    "Invalid ORDER_CONFIRMED event payload",
                    exception
            );
        }
    }
}