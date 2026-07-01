package org.zirota.orderservice.order;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.resttestclient.TestRestTemplate;
import org.springframework.boot.resttestclient.autoconfigure.AutoConfigureTestRestTemplate;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.*;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.containers.PostgreSQLContainer;
import org.zirota.orderservice.dto.*;
import org.zirota.orderservice.entity.OrderEntity;
import org.zirota.orderservice.entity.ReservationEntity;
import org.zirota.orderservice.entity.TicketPoolEntity;
import org.zirota.orderservice.entity.enums.OrderStatus;
import org.zirota.orderservice.entity.enums.OutboxEventStatus;
import org.zirota.orderservice.entity.enums.ReservationStatus;
import org.zirota.orderservice.repository.*;
import org.zirota.orderservice.service.OutboxService;
import org.zirota.orderservice.service.ReservationExpirationService;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.AssertionsForClassTypes.assertThat;

@Testcontainers
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {
        "ticketstorm.reservation-expiration.enabled=false",
        "ticketstorm.outbox-publisher.enabled=false",
                "ticketstorm.reserve-rate-limit.enabled=false"
})
@AutoConfigureTestRestTemplate
public class OrderReservationConcurrencyTest {

    @Container
    static PostgreSQLContainer<?> container = new PostgreSQLContainer<>("postgres:16")
            .withDatabaseName("ticketstorm_order_test").withUsername("ticketstorm").withPassword("ticketstorm");

    @DynamicPropertySource
    static void configureProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", container::getJdbcUrl);
        registry.add("spring.datasource.password", container::getPassword);
        registry.add("spring.datasource.username", container::getUsername);
    }

    @Autowired
    private TestRestTemplate restTemplate;

    @Autowired
    private ReservationExpirationService reservationExpirationService;

    @Autowired
    private TicketPoolRepository ticketPoolRepository;

    @Autowired
    private ReservationRepository reservationRepository;

    @Autowired
    private OrderRepository orderRepository;

    @Autowired
    private EventRepository eventRepository;

    @Autowired
    private OutboxEventRepository outboxEventRepository;

    @BeforeEach
    void cleanDatabase() {
        outboxEventRepository.deleteAll();
        orderRepository.deleteAll();
        reservationRepository.deleteAll();
        ticketPoolRepository.deleteAll();
        eventRepository.deleteAll();
    }

    @Test
    void shouldNotOversellTickets() throws Exception {
        int capacity = 10;
        int attempts = 100;

        EventResponse event = createEvent();
        TicketPoolResponse ticketpool = createTicketPool(event.id(), capacity);
        activateSale(event.id());

        ExecutorService executor = Executors.newFixedThreadPool(20);
        CountDownLatch startLatch = new CountDownLatch(1);
        CountDownLatch endLatch = new CountDownLatch(attempts);

        AtomicInteger successCount = new AtomicInteger(0);
        AtomicInteger conflictCount = new AtomicInteger(0);
        AtomicInteger unexpectedCount = new AtomicInteger(0);

        for (int i =0; i< attempts; i++) {
            executor.submit(() -> {
                try {
                    startLatch.await();

                    ResponseEntity<ReserveTicketResponse> response = reserveTicket(
                            event.id(),
                            ticketpool.id(),
                            UUID.randomUUID()
                    );

                    if (response.getStatusCode() == HttpStatus.CREATED) {
                        successCount.incrementAndGet();
                    } else if (response.getStatusCode() == HttpStatus.CONFLICT) {
                        conflictCount.incrementAndGet();
                    } else {unexpectedCount.incrementAndGet();}
                    } catch (Exception e) {
                    unexpectedCount.incrementAndGet();
                } finally {
                    endLatch.countDown();
                }

                }
            );
        }

        startLatch.countDown();
        boolean completed = endLatch.await(30, TimeUnit.SECONDS);
        executor.shutdown();
        assertThat(completed).isTrue();
        assertThat(unexpectedCount.get()).isZero();

        assertThat(successCount.get()).isEqualTo(capacity);
        assertThat(conflictCount.get()).isEqualTo(attempts - capacity);

        TicketPoolEntity savedTicketPool = ticketPoolRepository.findById(ticketpool.id()).orElseThrow();

        assertThat(savedTicketPool.getAvailableCapacity()).isZero();
        assertThat(savedTicketPool.getReservedCapacity()).isEqualTo(capacity);
        assertThat(savedTicketPool.getSoldCapacity()).isZero();

        assertThat(reservationRepository.countByTicketPoolId(ticketpool.id())).isEqualTo(capacity);
        assertThat(orderRepository.countByTicketPoolId(ticketpool.id())).isEqualTo(capacity);


    }

    @Test
    void shouldReturnSameOrder() throws Exception {
        int capacity = 10;
        EventResponse event = createEvent();
        TicketPoolResponse ticketpool = createTicketPool(event.id(), capacity);
        activateSale(event.id());

        UUID userId = UUID.randomUUID();
        UUID idempotencyKey= UUID.randomUUID();

        ResponseEntity<ReserveTicketResponse> firstResponse = reserveTicket(event.id(), ticketpool.id(),
                userId,idempotencyKey);

        ResponseEntity<ReserveTicketResponse> secondResponse = reserveTicket(event.id(),ticketpool.id(),
                userId,idempotencyKey);

        assertThat(firstResponse.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(secondResponse.getStatusCode()).isEqualTo(HttpStatus.CREATED);

        ReserveTicketResponse firstBody = firstResponse.getBody();
        ReserveTicketResponse secondBody = secondResponse.getBody();

        assertThat(firstBody).isNotNull();
        assertThat(secondBody).isNotNull();

        assertThat(secondBody.orderId()).isEqualTo(firstBody.orderId());
        assertThat(secondBody.reservationId()).isEqualTo(firstBody.reservationId());
        assertThat(secondBody.eventId()).isEqualTo(firstBody.eventId());
        assertThat(secondBody.ticketPoolId()).isEqualTo(firstBody.ticketPoolId());
        assertThat(secondBody.userId()).isEqualTo(firstBody.userId());

        TicketPoolEntity savedTicketPool = ticketPoolRepository.findById(ticketpool.id()).orElseThrow();

        assertThat(savedTicketPool.getAvailableCapacity()).isEqualTo(capacity-1);
        assertThat(savedTicketPool.getReservedCapacity()).isEqualTo(1);
        assertThat(savedTicketPool.getSoldCapacity()).isZero();

        assertThat(orderRepository.countByUserIdAndIdempotencyKey(userId, idempotencyKey)).isEqualTo(1);
        assertThat(orderRepository.countByTicketPoolId(ticketpool.id())).isEqualTo(1);

        assertThat(reservationRepository.countByTicketPoolId(ticketpool.id()))
                .isEqualTo(1);
    }

    @Test
    void shouldExpireReservations() {
        int capacity = 10;
        EventResponse event = createEvent();
        TicketPoolResponse ticketPool = createTicketPool(event.id(), capacity);
        activateSale(event.id());
        UUID userId = UUID.randomUUID();
        UUID idempotencyKey= UUID.randomUUID();

        ResponseEntity<ReserveTicketResponse> reserveResponse = reserveTicket(
                event.id(),ticketPool.id(),userId,idempotencyKey);

        assertThat(reserveResponse.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(reserveResponse.getBody()).isNotNull();

        TicketPoolEntity afterReserveTicketPool = ticketPoolRepository.findById(ticketPool.id())
                .orElseThrow();

        assertThat(afterReserveTicketPool.getAvailableCapacity()).isEqualTo(capacity - 1);
        assertThat(afterReserveTicketPool.getReservedCapacity()).isEqualTo(1);

        int expiredCount = reservationExpirationService.expireExpiredReservations(LocalDateTime.now().plusMinutes(11));
        assertThat(expiredCount).isEqualTo(1);

        TicketPoolEntity afterExpirationTicketPool = ticketPoolRepository.findById(ticketPool.id()).orElseThrow();

        assertThat(afterExpirationTicketPool.getAvailableCapacity()).isEqualTo(capacity);
        assertThat(afterExpirationTicketPool.getReservedCapacity()).isZero();
        assertThat(afterExpirationTicketPool.getSoldCapacity()).isZero();

        assertThat(reservationRepository.countByTicketPoolIdAndStatus(ticketPool.id(),
                ReservationStatus.EXPIRED)).isEqualTo(1);

        assertThat(orderRepository.findByReservationId(reserveResponse.getBody().reservationId()))
                .isPresent()
                .get()
                .extracting(OrderEntity::getStatus)
                .isEqualTo(OrderStatus.CANCELLED);
    }

    @Test
    void shouldConfirmReservedOrder() {
        int capacity = 10;

        EventResponse event = createEvent();
        TicketPoolResponse ticketPool = createTicketPool(event.id(), capacity);
        activateSale(event.id());
        UUID userId = UUID.randomUUID();
        UUID idempotencyKey= UUID.randomUUID();
        ResponseEntity<ReserveTicketResponse> reserveResponse = reserveTicket(
                event.id(),ticketPool.id(),userId,idempotencyKey);

        assertThat(reserveResponse.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(reserveResponse.getBody()).isNotNull();
        UUID orderId = reserveResponse.getBody().orderId();

        ResponseEntity<OrderResponse> confirmResponse = confirmOrder(orderId,userId);

        assertThat(confirmResponse.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(confirmResponse.getBody()).isNotNull();
        assertThat(confirmResponse.getBody().status()).isEqualTo(OrderStatus.CONFIRMED);

        TicketPoolEntity savedTicketPool = ticketPoolRepository.findById(ticketPool.id()).orElseThrow();

        assertThat(savedTicketPool.getAvailableCapacity()).isEqualTo(capacity - 1);
        assertThat(savedTicketPool.getReservedCapacity()).isZero();
        assertThat(savedTicketPool.getSoldCapacity()).isEqualTo(1);

        OrderEntity order = orderRepository.findById(orderId).orElseThrow();

        assertThat(order.getStatus()).isEqualTo(OrderStatus.CONFIRMED);

        ReservationEntity savedReservation = reservationRepository
                .findById(reserveResponse.getBody().reservationId()).orElseThrow();
        assertThat(savedReservation.getStatus()).isEqualTo(ReservationStatus.CONFIRMED);
        assertThat(savedReservation.getConfirmedAt()).isNotNull();


    }

    @Test
    void shouldCreateOutboxEventWhenOrderConfirmed() {
        int capacity = 10;

        EventResponse event = createEvent();
        TicketPoolResponse ticketPool = createTicketPool(event.id(), capacity);
        activateSale(event.id());

        UUID userId = UUID.randomUUID();
        UUID idempotencyKey = UUID.randomUUID();

        ResponseEntity<ReserveTicketResponse> reserveResponse = reserveTicket(
                event.id(),
                ticketPool.id(),
                userId,
                idempotencyKey
        );

        assertThat(reserveResponse.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(reserveResponse.getBody()).isNotNull();

        UUID orderId = reserveResponse.getBody().orderId();

        ResponseEntity<OrderResponse> confirmResponse = confirmOrder(orderId, userId);

        assertThat(confirmResponse.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(confirmResponse.getBody()).isNotNull();
        assertThat(confirmResponse.getBody().status()).isEqualTo(OrderStatus.CONFIRMED);

        assertThat(outboxEventRepository.countByAggregateIdAndEventType(orderId, "ORDER_CONFIRMED"))
                .isEqualTo(1);

        assertThat(outboxEventRepository.countByStatus(OutboxEventStatus.NEW))
                .isEqualTo(1);
    }

    @Test
    void shouldNotCreateDuplicateOutboxEvent() {
        int capacity = 10;
        EventResponse event = createEvent();
        TicketPoolResponse ticketPool = createTicketPool(event.id(), capacity);
        activateSale(event.id());
        UUID userId = UUID.randomUUID();
        UUID idempotencyKey= UUID.randomUUID();
        ResponseEntity<ReserveTicketResponse> reserveResponse = reserveTicket(
                event.id(),ticketPool.id(),userId,idempotencyKey
        );

        assertThat(reserveResponse.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(reserveResponse.getBody()).isNotNull();

        UUID orderId = reserveResponse.getBody().orderId();

        ResponseEntity<OrderResponse> firstConfirm = confirmOrder(orderId,userId);
        ResponseEntity<OrderResponse> secondConfirm = confirmOrder(orderId,userId);

        assertThat(firstConfirm.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(secondConfirm.getStatusCode()).isEqualTo(HttpStatus.OK);

        assertThat(firstConfirm.getBody()).isNotNull();
        assertThat(secondConfirm.getBody()).isNotNull();

        assertThat(secondConfirm.getBody().id()).isEqualTo(firstConfirm.getBody().id());
        assertThat(secondConfirm.getBody().status()).isEqualTo(OrderStatus.CONFIRMED);

        assertThat(outboxEventRepository.countByAggregateIdAndEventType(orderId, "ORDER_CONFIRMED"))
                .isEqualTo(1);
    }






    private EventResponse createEvent() {
        CreateEventRequest request = new CreateEventRequest(
                "Big Ass Concert",
                "Moscow",
                "Stadium",
                LocalDateTime.now().plusMonths(1),
                LocalDateTime.now().minusMinutes(1)
        );

        ResponseEntity<EventResponse> response = restTemplate.postForEntity(
                "/admin/events",
                request,
                EventResponse.class
        );

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        return response.getBody();
    }

    private ResponseEntity<OrderResponse> confirmOrder(UUID orderId, UUID userId) {
        HttpHeaders headers = new HttpHeaders();
        headers.set("X-User-Id", userId.toString());

        HttpEntity<Void> entity = new HttpEntity<>(headers);

        return restTemplate.postForEntity("/orders/"+orderId+"/confirm",entity,OrderResponse.class);
    }

    private TicketPoolResponse createTicketPool(UUID eventId, int capacity) {
        CreateTicketPoolRequest request = new CreateTicketPoolRequest(
                "Regular",
                BigDecimal.valueOf(4990),
                "RUB",
                capacity
        );

        ResponseEntity<TicketPoolResponse> response = restTemplate.postForEntity(
                "/admin/events/" + eventId + "/ticket-pools",
                request,
                TicketPoolResponse.class
        );

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        return response.getBody();
    }

    private void activateSale(UUID eventId) {
        ResponseEntity<EventResponse> response = restTemplate.postForEntity(
                "/admin/events/" + eventId + "/activate-sale",
                null,
                EventResponse.class
        );

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
    }

    private ResponseEntity<ReserveTicketResponse> reserveTicket(UUID eventId, UUID ticketPoolId, UUID userId) {
        return reserveTicket(eventId, ticketPoolId, userId, UUID.randomUUID());
    }

    private ResponseEntity<ReserveTicketResponse> reserveTicket(
            UUID eventId,
            UUID ticketPoolId,
            UUID userId,
            UUID idempotencyKey
    ) {
        ReserveTicketRequest request = new ReserveTicketRequest(eventId, ticketPoolId);

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.set("X-User-Id", userId.toString());
        headers.set("Idempotency-Key", idempotencyKey.toString());

        HttpEntity<ReserveTicketRequest> entity = new HttpEntity<>(request, headers);

        return restTemplate.postForEntity(
                "/orders/reserve",
                entity,
                ReserveTicketResponse.class
        );
    }
}

