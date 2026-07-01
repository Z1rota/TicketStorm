package org.zirota.ticketstorm.worker.consumer;


import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
public class OrderConfirmedConsumer {
    private static final Logger log = LoggerFactory.getLogger(OrderConfirmedConsumer.class);

    @KafkaListener(
            topics="order.confirmed",
            groupId = "ticket-worker-service"
    )
    public void consume(String payload) {
        log.info("Receiver ORDER_CONFIRMED event: {}", payload);

        log.info("Ticket generated and email sending simulated for event payload: {}", payload);

    }


}
