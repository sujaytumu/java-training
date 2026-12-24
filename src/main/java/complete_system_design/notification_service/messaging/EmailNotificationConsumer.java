package complete_system_design.notification_service.messaging;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import complete_system_design.notification_service.config.RabbitConfig;
import complete_system_design.notification_service.model.NotificationLog;
import complete_system_design.notification_service.repo.NotificationLogRepository;

import java.nio.charset.StandardCharsets;

// Consumes notification.email.queue.
//  - success            -> one row in notification_log, message acknowledged
//  - exception          -> retried 3 times (application.properties), then rejected -> dead-letter queue
//  - same event again   -> ignored (idempotent consumer), message acknowledged
@Component
public class EmailNotificationConsumer {
    private static final Logger log = LoggerFactory.getLogger(EmailNotificationConsumer.class);

    private final NotificationLogRepository logs;
    private final ObjectMapper mapper;

    public EmailNotificationConsumer(NotificationLogRepository logs, ObjectMapper mapper) {
        this.logs = logs;
        this.mapper = mapper;
    }

    @RabbitListener(queues = RabbitConfig.EMAIL_QUEUE)
    @Transactional
    public void onMessage(Message message) {
        // We read the raw bytes ourselves, so it works whatever content-type the publisher set.
        String json = new String(message.getBody(), StandardCharsets.UTF_8);
        EventEnvelope e = parse(json);

        // Learning switch: a message containing [FORCE_FAIL] always fails, so you can watch retry + DLQ.
        if (e.message() != null && e.message().contains("[FORCE_FAIL]")) {
            throw new IllegalStateException("Simulated failure for event " + e.eventId());
        }

        // Idempotency check FIRST. RabbitMQ and the outbox are at-least-once, so duplicates will arrive.
        // (We do not catch DataIntegrityViolationException around save: inside a transaction that would mark it
        //  rollback-only. The unique column still protects against two consumers racing; the loser fails once,
        //  is retried, and then sees the row here and skips.)
        if (logs.existsByEventId(e.eventId())) {
            log.info("Duplicate ignored eventId={} type={}", e.eventId(), e.eventType());
            return;
        }

        // A real system would call an email / SMS provider here. If that call throws, the transaction rolls back,
        // no row is saved, and the retry can run again cleanly.
        logs.save(new NotificationLog(e.eventId(), e.eventType(), e.message(), "EMAIL", "SENT", e.correlationId()));
        log.info("EMAIL 'sent' eventId={} type={} cid={} message={}", e.eventId(), e.eventType(), e.correlationId(), e.message());
    }

    private EventEnvelope parse(String json) {
        try {
            EventEnvelope e = mapper.readValue(json, EventEnvelope.class);
            if (e.eventId() == null || e.eventType() == null) {
                throw new IllegalArgumentException("eventId and eventType are required");
            }
            return e;
        } catch (JsonProcessingException ex) {
            throw new IllegalArgumentException("Invalid event JSON", ex);
        }
    }
}
