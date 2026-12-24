package complete_system_design.hr_core.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.MDC;
import org.springframework.stereotype.Service;
import complete_system_design.hr_core.config.BrokerConfig;
import complete_system_design.hr_core.messaging.EventEnvelope;
import complete_system_design.hr_core.model.OutboxEvent.Target;

import java.time.Instant;
import java.util.Locale;
import java.util.UUID;

// CSD Phase 3: same public methods as Week 5 (so EmployeeService, LeaveService and PayrollService barely change),
// but the work inside is different.
//
// Week 5: registered an afterCommit callback that sent to Kafka / RabbitMQ directly.
//         If the broker was down at that moment the error was only logged and the event was lost.
// Now:    writes an outbox row INSIDE the caller's transaction. The row commits (or rolls back) together with the
//         business data, and OutboxPublisher sends it later and retries until the broker accepts it.
@Service
public class MessagingService {
    private final OutboxService outbox;
    private final ObjectMapper objectMapper;

    public MessagingService(OutboxService outbox, ObjectMapper objectMapper) {
        this.outbox = outbox;
        this.objectMapper = objectMapper;
    }

    // Same signature as Week 5. For EMPLOYEE events the employee is the aggregate itself.
    public void publishKafka(String topic, String key, String eventType,
                             String aggregateType, Long aggregateId, String message) {
        Long employeeId = "EMPLOYEE".equals(aggregateType) ? aggregateId : null;
        publishKafka(topic, key, eventType, aggregateType, aggregateId, employeeId, message);
    }

    // New: also says WHICH employee the event is about (used by analytics).
    public void publishKafka(String topic, String key, String eventType,
                             String aggregateType, Long aggregateId, Long employeeId, String message) {
        EventEnvelope event = envelope(eventType, aggregateType, aggregateId, employeeId, message);
        outbox.add(Target.KAFKA, topic, key, event.eventId(), toJson(event));
    }

    public void sendRabbitNotification(String eventType, String message) {
        EventEnvelope event = envelope(eventType, "NOTIFICATION", null, null, message);
        // CSD Phase 4: topic exchange + routing key derived from the event type: LEAVE_APPLIED -> leave.applied
        // old (Phase 3): outbox.add(Target.RABBIT, BrokerConfig.EXCHANGE, BrokerConfig.ROUTING_KEY, ...)
        String routingKey = eventType.toLowerCase(Locale.ROOT).replace('_', '.');
        outbox.add(Target.RABBIT, BrokerConfig.HR_EXCHANGE, routingKey, event.eventId(), toJson(event));
    }

    private EventEnvelope envelope(String eventType, String aggregateType, Long aggregateId,
                                   Long employeeId, String message) {
        // MDC "cid" was set by CorrelationIdFilter for the current HTTP request.
        return new EventEnvelope(UUID.randomUUID().toString(), eventType, 1, aggregateType, aggregateId,
                employeeId, message, MDC.get("cid"), Instant.now());
    }

    private String toJson(EventEnvelope event) {
        try {
            return objectMapper.writeValueAsString(event);
        } catch (JsonProcessingException ex) {
            throw new IllegalStateException("Could not serialize messaging event", ex);
        }
    }

    // Old Week 5 event shape, kept for reference (replaced by EventEnvelope).
    public record HrEvent(String eventId, String eventType, String aggregateType,
                          Long aggregateId, String message, Instant occurredAt) {
    }
}
