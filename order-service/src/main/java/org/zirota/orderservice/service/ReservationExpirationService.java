package org.zirota.orderservice.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.zirota.orderservice.entity.OrderEntity;
import org.zirota.orderservice.entity.ReservationEntity;
import org.zirota.orderservice.entity.TicketPoolEntity;
import org.zirota.orderservice.entity.enums.OrderStatus;
import org.zirota.orderservice.entity.enums.ReservationStatus;
import org.zirota.orderservice.repository.OrderRepository;
import org.zirota.orderservice.repository.ReservationRepository;
import org.zirota.orderservice.repository.TicketPoolRepository;

import java.time.LocalDateTime;
import java.util.List;


@Service
public class ReservationExpirationService {

    private ReservationRepository reservationRepository;
    private OrderRepository orderRepository;
    private TicketPoolRepository ticketPoolRepository;
    public ReservationExpirationService(ReservationRepository reservationRepository,
                                        OrderRepository orderRepository, TicketPoolRepository ticketPoolRepository) {
        this.reservationRepository = reservationRepository;
        this.orderRepository = orderRepository;
        this.ticketPoolRepository = ticketPoolRepository;
    }

    @Transactional
    public int expireExpiredReservations(LocalDateTime now) {
        List<ReservationEntity> expiredReservations =
                reservationRepository.findExpiredReservationsForUpdate(ReservationStatus.ACTIVE,now);

        for (ReservationEntity reservation : expiredReservations) {
            TicketPoolEntity ticketPool = ticketPoolRepository.findByIdForUpdate(reservation.getTicketPoolId()).orElseThrow(
                    () -> new IllegalStateException("Ticket pool not found for reservation " + reservation.getId()));

            ticketPool.setReservedCapacity(ticketPool.getReservedCapacity()-1);
            ticketPool.setAvailableCapacity(ticketPool.getAvailableCapacity()+1);
            reservation.setStatus(ReservationStatus.EXPIRED);

            OrderEntity order = orderRepository.findByReservationId(reservation.getId()).orElseThrow(
                    () -> new IllegalStateException("order not found for reservation " +reservation.getId()));

            order.setStatus(OrderStatus.CANCELLED);
            order.setUpdatedAt(now);
        }
        return expiredReservations.size();

    }
}
