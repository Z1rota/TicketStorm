package org.zirota.orderservice.service;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
@ConditionalOnProperty(
        name = "ticketstorm.reserve-rate-limit.enabled",
        havingValue = "false"
)
public class NoOpReserveAdmissionControl implements ReserveAdmissionControl {

    @Override
    public void checkLimit(UUID eventId) {
        //rate limit disabled
    }
}
