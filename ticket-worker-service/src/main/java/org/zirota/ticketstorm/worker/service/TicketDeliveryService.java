package org.zirota.ticketstorm.worker.service;


import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.zirota.ticketstorm.worker.event.OrderConfirmedEvent;
import org.zirota.ticketstorm.worker.repository.TicketDeliveryRepository;

import java.time.LocalDateTime;

@Service
public class TicketDeliveryService {

    private static final Logger log =
            LoggerFactory.getLogger(TicketDeliveryService.class);

    private final TicketDeliveryRepository ticketDeliveryRepository;

    public TicketDeliveryService(
            TicketDeliveryRepository ticketDeliveryRepository
    ) {
        this.ticketDeliveryRepository = ticketDeliveryRepository;
    }

    @Transactional
    public void process(OrderConfirmedEvent event) {
        boolean newEvent = ticketDeliveryRepository.tryCreate(
                event,
                LocalDateTime.now()
        );

        if (!newEvent) {
            log.info(
                    "Duplicate ORDER_CONFIRMED event ignored for orderId={}",
                    event.orderId()
            );
            return;
        }
        log.info(
                "Ticket generated for orderId={}, userId={}, eventId={}",
                event.orderId(),
                event.userId(),
                event.eventId()
        );

        log.info(
                "Email sending simulated for orderId={}",
                event.orderId()
        );

        ticketDeliveryRepository.markProcessed(
                event.orderId(),
                LocalDateTime.now()
        );
    }
}