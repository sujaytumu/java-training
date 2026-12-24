package complete_system_design.payroll_service.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.MDC;
import org.springframework.stereotype.Service;
import complete_system_design.payroll_service.config.BrokerConfig;
import complete_system_design.payroll_service.messaging.EventEnvelope;
import complete_system_design.payroll_service.model.OutboxEvent.Target;

import java.time.Instant;
import java.util.Locale;
import java.util.UUID;

// payroll-service has its OWN outbox (copied from hr-core, not shared): each service must be able to publish
// its events even when other services are down.
// It writes outbox rows INSIDE the caller's transaction; OutboxPublisher sends them later and retries.
@Service
public class MessagingService {
    private final OutboxService outbox;
    private final ObjectMapper objectMapper;

    public MessagingService(OutboxService outbox, ObjectMapper objectMapper) {
        this.outbox = outbox;
        this.objectMapper = objectMapper;
    }

    public void publishKafka(String topic, String key, String eventType,
                             String aggregateType, Long aggregateId, Long employeeId, String message) {
        EventEnvelope event = envelope(eventType, aggregateType, aggregateId, employeeId, message);
        outbox.add(Target.KAFKA, topic, key, event.eventId(), toJson(event));
    }

    public void sendRabbitNotification(String eventType, String message, Long employeeId) {
        EventEnvelope event = envelope(eventType, "NOTIFICATION", null, employeeId, message);
        // PAYROLL_GENERATED -> payroll.generated
        String routingKey = eventType.toLowerCase(Locale.ROOT).replace('_', '.');
        outbox.add(Target.RABBIT, BrokerConfig.HR_EXCHANGE, routingKey, event.eventId(), toJson(event));
    }

    private EventEnvelope envelope(String eventType, String aggregateType, Long aggregateId,
                                   Long employeeId, String message) {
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
}
