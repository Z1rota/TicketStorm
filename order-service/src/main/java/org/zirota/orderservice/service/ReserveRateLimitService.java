package org.zirota.orderservice.service;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.zirota.orderservice.exception.TooManyRequestsException;

import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.UUID;

@Service
@ConditionalOnProperty(
        name = "ticketstorm.reserve-rate-limit.enabled",
        havingValue = "true",
        matchIfMissing = true
)
public class ReserveRateLimitService implements ReserveAdmissionControl {
    private final static DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyyMMddHHmm");
    private final StringRedisTemplate stringRedisTemplate;
    private final int maxAttemptsPerMinute;
    private final RedisTemplate redisTemplate;

    public ReserveRateLimitService(StringRedisTemplate stringRedisTemplate,
                                   @Value("${ticketstorm.reserve-rate-limit.max-attempts-per-minute:100}")
                                   int maxAttemptsPerMinute, @Qualifier("redisTemplate") RedisTemplate redisTemplate) {
        this.stringRedisTemplate = stringRedisTemplate;
        this.maxAttemptsPerMinute = maxAttemptsPerMinute;
        this.redisTemplate = redisTemplate;
    }

    public void checkLimit(UUID eventId) {
        String key = buildKey(eventId);

        Long attempts = redisTemplate.opsForValue().increment(key);
        if (attempts != null & attempts == 1) {
            redisTemplate.expire(key, Duration.ofMinutes(2));
        }

        if (attempts != null && attempts >= maxAttemptsPerMinute) {
            throw new TooManyRequestsException("Too many Reservation requests. Try again later");
        }
    }

    private String buildKey(UUID eventId) {
        String minute = LocalDateTime.now().format(formatter);
        return "ticketstorm:reserve-rate-limit:event:" + eventId + ":minute:" + minute;
    }

}
