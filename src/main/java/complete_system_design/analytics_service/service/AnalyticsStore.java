package complete_system_design.analytics_service.service;

import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ZSetOperations;
import org.springframework.stereotype.Service;
import complete_system_design.analytics_service.messaging.EventEnvelope;

import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

// All Redis work in one place. Four Redis data types, each used for what it is good at:
//   Hash        analytics:event-counts       eventType -> how many
//   List        analytics:recent             last 20 events (LPUSH + LTRIM keeps it capped)
//   Sorted set  analytics:leave-applicants   employeeId scored by number of leave applications
//   String      processed:analytics:{id}     idempotency marker with a 24 hour TTL
@Service
public class AnalyticsStore {
    private static final String COUNTS = "analytics:event-counts";
    private static final String RECENT = "analytics:recent";
    private static final String APPLICANTS = "analytics:leave-applicants";
    private static final String PROCESSED = "processed:analytics:";

    private final StringRedisTemplate redis;

    public AnalyticsStore(StringRedisTemplate redis) {
        this.redis = redis;
    }

    // SET key 1 NX EX 86400: true only for the FIRST caller with this eventId.
    public boolean markFirstTime(String eventId) {
        Boolean first = redis.opsForValue().setIfAbsent(PROCESSED + eventId, "1", Duration.ofHours(24));
        return Boolean.TRUE.equals(first);
    }

    // Used when processing failed AFTER marking, so the retry is not mistaken for a duplicate.
    public void unmark(String eventId) {
        redis.delete(PROCESSED + eventId);
    }

    public void apply(EventEnvelope e) {
        redis.opsForHash().increment(COUNTS, e.eventType(), 1);

        String line = e.eventType() + " | " + e.message() + " | cid=" + e.correlationId() + " | " + e.occurredAt();
        redis.opsForList().leftPush(RECENT, line);
        redis.opsForList().trim(RECENT, 0, 19);

        if ("LEAVE_APPLIED".equals(e.eventType()) && e.employeeId() != null) {
            redis.opsForZSet().incrementScore(APPLICANTS, String.valueOf(e.employeeId()), 1);
        }
    }

    public Map<String, Object> summary() {
        Map<String, Object> out = new LinkedHashMap<>();

        Map<Object, Object> counts = redis.opsForHash().entries(COUNTS);
        Map<String, Long> countsOut = new LinkedHashMap<>();
        counts.forEach((k, v) -> countsOut.put(String.valueOf(k), Long.parseLong(String.valueOf(v))));
        out.put("eventCounts", countsOut);

        List<String> recent = redis.opsForList().range(RECENT, 0, -1);
        out.put("recentEvents", recent == null ? List.of() : recent);

        Set<ZSetOperations.TypedTuple<String>> top = redis.opsForZSet().reverseRangeWithScores(APPLICANTS, 0, 4);
        List<Map<String, Object>> topOut = new ArrayList<>();
        if (top != null) {
            for (ZSetOperations.TypedTuple<String> t : top) {
                Map<String, Object> row = new LinkedHashMap<>();
                row.put("employeeId", t.getValue());
                row.put("leaveApplications", t.getScore() == null ? 0 : t.getScore().longValue());
                topOut.add(row);
            }
        }
        out.put("topLeaveApplicants", topOut);
        return out;
    }
}
