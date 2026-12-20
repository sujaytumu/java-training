package complete_system_design.hr_core.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cache.Cache;
import org.springframework.cache.annotation.CachingConfigurer;
import org.springframework.cache.interceptor.CacheErrorHandler;
import org.springframework.context.annotation.Configuration;

// CSD Phase 2d: a cache must never take the application down.
// By default, if Redis is unreachable, @Cacheable throws and the API returns 500.
// This handler logs a warning and lets the method run against MySQL instead ("fail-open").
@Configuration
public class CacheErrorConfig implements CachingConfigurer {
    private static final Logger log = LoggerFactory.getLogger(CacheErrorConfig.class);

    @Override
    public CacheErrorHandler errorHandler() {
        return new CacheErrorHandler() {
            @Override
            public void handleCacheGetError(RuntimeException e, Cache cache, Object key) {
                log.warn("Cache GET skipped ({} / {}): {}", cache.getName(), key, e.getMessage());
            }

            @Override
            public void handleCachePutError(RuntimeException e, Cache cache, Object key, Object value) {
                log.warn("Cache PUT skipped ({} / {}): {}", cache.getName(), key, e.getMessage());
            }

            @Override
            public void handleCacheEvictError(RuntimeException e, Cache cache, Object key) {
                // Note: a missed eviction can leave an old value in Redis until its 5 minute TTL ends.
                log.warn("Cache EVICT skipped ({} / {}): {}", cache.getName(), key, e.getMessage());
            }

            @Override
            public void handleCacheClearError(RuntimeException e, Cache cache) {
                log.warn("Cache CLEAR skipped ({}): {}", cache.getName(), e.getMessage());
            }
        };
    }
}
