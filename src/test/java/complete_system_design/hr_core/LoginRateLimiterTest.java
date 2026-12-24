package complete_system_design.hr_core;

import org.junit.jupiter.api.Test;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import complete_system_design.hr_core.exception.TooManyRequestsException;
import complete_system_design.hr_core.service.LoginRateLimiter;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

// The sixth attempt in a window is refused; a Redis outage must NOT block logins (fail-open).
class LoginRateLimiterTest {

    @SuppressWarnings("unchecked")
    private StringRedisTemplate redisReturning(Long count) {
        StringRedisTemplate redis = mock(StringRedisTemplate.class);
        ValueOperations<String, String> ops = mock(ValueOperations.class);
        when(redis.opsForValue()).thenReturn(ops);
        when(ops.increment("rl:login:admin")).thenReturn(count);
        return redis;
    }

    @Test
    void fifthAttemptIsAllowed() {
        LoginRateLimiter limiter = new LoginRateLimiter(redisReturning(5L), 5, 60);
        assertDoesNotThrow(() -> limiter.check("admin"));
    }

    @Test
    void sixthAttemptIsRefused() {
        LoginRateLimiter limiter = new LoginRateLimiter(redisReturning(6L), 5, 60);
        assertThrows(TooManyRequestsException.class, () -> limiter.check("admin"));
    }

    @Test
    @SuppressWarnings("unchecked")
    void redisDown_failsOpen() {
        StringRedisTemplate redis = mock(StringRedisTemplate.class);
        ValueOperations<String, String> ops = mock(ValueOperations.class);
        when(redis.opsForValue()).thenReturn(ops);
        when(ops.increment("rl:login:admin")).thenThrow(new RuntimeException("Redis is down"));
        LoginRateLimiter limiter = new LoginRateLimiter(redis, 5, 60);
        assertDoesNotThrow(() -> limiter.check("admin"));
    }
}
