package org.zirota.ticketstorm.order.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import org.zirota.orderservice.exception.TooManyRequestsException;
import org.zirota.orderservice.service.ReserveRateLimitService;

import java.time.Duration;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ReserveRateLimitServiceUnitTest {

    @Mock
    private StringRedisTemplate redisTemplate;

    @Mock
    private ValueOperations<String, String> valueOperations;

    private ReserveRateLimitService reserveRateLimitService;

    @BeforeEach
    void setUp() {
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);

        reserveRateLimitService = new ReserveRateLimitService(
                2,
                redisTemplate
        );
    }

    @Test
    void shouldAllowFirstAttemptAndSetExpiration() {
        UUID eventId = UUID.randomUUID();

        when(valueOperations.increment(anyString()))
                .thenReturn(1L);

        assertThatCode(() -> reserveRateLimitService.checkLimit(eventId))
                .doesNotThrowAnyException();

        ArgumentCaptor<String> keyCaptor =
                ArgumentCaptor.forClass(String.class);

        verify(valueOperations).increment(keyCaptor.capture());

        String redisKey = keyCaptor.getValue();

        assertThat(redisKey)
                .startsWith(
                        "ticketstorm:reserve-rate-limit:event:"
                                + eventId
                                + ":minute:"
                );

        verify(redisTemplate).expire(
                redisKey,
                Duration.ofMinutes(2)
        );
    }

    @Test
    void shouldAllowAttemptWithinLimit() {
        UUID eventId = UUID.randomUUID();

        when(valueOperations.increment(anyString()))
                .thenReturn(2L);

        assertThatCode(() -> reserveRateLimitService.checkLimit(eventId))
                .doesNotThrowAnyException();

        verify(valueOperations).increment(anyString());

        verify(redisTemplate, never())
                .expire(anyString(), any(Duration.class));
    }

    @Test
    void shouldRejectAttemptWhenLimitExceeded() {
        UUID eventId = UUID.randomUUID();

        when(valueOperations.increment(anyString()))
                .thenReturn(3L);

        assertThatThrownBy(() -> reserveRateLimitService.checkLimit(eventId))
                .isInstanceOf(TooManyRequestsException.class)
                .hasMessage("Too many Reservation requests. Try again later");

        verify(valueOperations).increment(anyString());
    }
}