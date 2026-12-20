package complete_system_design.hr_core.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import complete_system_design.hr_core.exception.TooManyRequestsException;

import java.time.Duration;

// CSD Phase 2a: allows only a few login attempts per minute for one username.
// Redis INCR is atomic: two requests at the same moment can never both read "4".
@Service
public class LoginRateLimiter {
    private static final Logger log = LoggerFactory.getLogger(LoginRateLimiter.class);

    private final StringRedisTemplate redis;
    private final int maxAttempts;
    private final Duration window;

    public LoginRateLimiter(StringRedisTemplate redis,
                            @Value("${app.security.login-max-attempts:5}") int maxAttempts,
                            @Value("${app.security.login-window-seconds:60}") long windowSeconds) {
        this.redis = redis;
        this.maxAttempts = maxAttempts;
        this.window = Duration.ofSeconds(windowSeconds);
    }

    // Call BEFORE checking the password. Throws TooManyRequestsException when the limit is passed.
    public void check(String username) {
        String key = key(username);
        try {
            Long n = redis.opsForValue().increment(key);
            if (n != null && n == 1) {
                // first attempt starts the window; the key deletes itself afterwards
                redis.expire(key, window);
            }
            if (n != null && n > maxAttempts) {
                throw new TooManyRequestsException("Too many login attempts. Try again in a minute.");
            }
        } catch (TooManyRequestsException e) {
            throw e;
        } catch (RuntimeException e) {
            // Fail-open: if Redis is down, do not block every login (the password check still protects the account).
            log.warn("Login rate limiter skipped, Redis unavailable: {}", e.getMessage());
        }
    }

    // A successful login clears the counter.
    public void reset(String username) {
        try {
            redis.delete(key(username));
        } catch (RuntimeException e) {
            log.warn("Login rate limiter reset skipped, Redis unavailable: {}", e.getMessage());
        }
    }

    private String key(String username) {
        return "rl:login:" + username.toLowerCase();
    }
}
