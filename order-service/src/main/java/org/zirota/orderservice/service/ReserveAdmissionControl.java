package org.zirota.orderservice.service;

import java.util.UUID;

public interface ReserveAdmissionControl {
    void checkLimit(UUID eventId);
}
