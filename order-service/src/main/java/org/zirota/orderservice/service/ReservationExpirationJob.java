package org.zirota.orderservice.service;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

@Component
public class ReservationExpirationJob {
    private final ReservationExpirationService reservationExpirationService;
    public ReservationExpirationJob(ReservationExpirationService reservationExpirationService) {
        this.reservationExpirationService = reservationExpirationService;
    }

    @Scheduled(fixedDelayString = "${ticketstorm.reservation-expiration.fixed-delay-ms:30000}")
    public void reservationExpiration() {
        reservationExpirationService.expireExpiredReservations(LocalDateTime.now());
    }
}
