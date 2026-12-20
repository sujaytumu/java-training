package complete_system_design.hr_core.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.time.Duration;
import java.util.List;
import java.util.UUID;

// CSD Phase 2c: a small distributed lock on Redis (works across many app instances, unlike synchronized).
// SET key token NX EX ttl = "set only if absent, and delete by itself after ttl".
@Service
public class RedisLock {
    private static final Logger log = LoggerFactory.getLogger(RedisLock.class);

    // Returned when Redis is down: we continue without a lock (the database unique constraint is the safety net).
    public static final String NO_LOCK = "NO_LOCK";

    // Delete the key only if it still holds MY token. Done in one Lua script so another owner's lock is never deleted
    // between a GET and a DEL.
    private static final DefaultRedisScript<Long> RELEASE = new DefaultRedisScript<>(
            "if redis.call('get', KEYS[1]) == ARGV[1] then return redis.call('del', KEYS[1]) else return 0 end",
            Long.class);

    private final StringRedisTemplate redis;

    public RedisLock(StringRedisTemplate redis) {
        this.redis = redis;
    }

    // Returns the owner token when the lock is acquired, or null when someone else holds it.
    public String tryLock(String key, Duration ttl) {
        String token = UUID.randomUUID().toString();
        try {
            Boolean ok = redis.opsForValue().setIfAbsent(key, token, ttl);
            return Boolean.TRUE.equals(ok) ? token : null;
        } catch (RuntimeException e) {
            log.warn("Redis lock skipped for {}, Redis unavailable: {}", key, e.getMessage());
            return NO_LOCK;
        }
    }

    public void release(String key, String token) {
        if (NO_LOCK.equals(token)) {
            return;
        }
        try {
            redis.execute(RELEASE, List.of(key), token);
        } catch (RuntimeException e) {
            log.warn("Redis lock release failed for {} (it will expire by itself): {}", key, e.getMessage());
        }
    }

    // Release only AFTER the database transaction has committed or rolled back.
    // If we released in a finally block, the lock would open BEFORE the commit, and a second request could
    // read the old state while the first one is still committing.
    public void releaseAfterTransaction(String key, String token) {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCompletion(int status) {
                    release(key, token);
                }
            });
        } else {
            release(key, token);
        }
    }
}
