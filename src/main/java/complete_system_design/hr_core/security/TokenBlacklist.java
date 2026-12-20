package complete_system_design.hr_core.security;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;

// CSD Phase 2b: logout for stateless JWT.
// A JWT cannot be "deleted", so on logout we remember its id (jti) in Redis until the token would expire anyway.
@Service
public class TokenBlacklist {
    private static final Logger log = LoggerFactory.getLogger(TokenBlacklist.class);
    private static final String PREFIX = "jwt:bl:";

    private final StringRedisTemplate redis;

    public TokenBlacklist(StringRedisTemplate redis) {
        this.redis = redis;
    }

    // Throws if Redis is unavailable: the caller must know the logout was NOT recorded.
    public void revoke(String jti, Instant expiresAt) {
        Duration ttl = Duration.between(Instant.now(), expiresAt);
        if (ttl.isNegative() || ttl.isZero()) {
            return; // already expired, nothing to remember
        }
        redis.opsForValue().set(PREFIX + jti, "1", ttl);
    }

    // Fail-open: if Redis is down we cannot check, so we accept the token (and log it).
    // Trade-off: availability over strict logout. A stricter system could fail closed here.
    public boolean isRevoked(String jti) {
        try {
            return Boolean.TRUE.equals(redis.hasKey(PREFIX + jti));
        } catch (RuntimeException e) {
            log.warn("Token blacklist check skipped, Redis unavailable: {}", e.getMessage());
            return false;
        }
    }
}
