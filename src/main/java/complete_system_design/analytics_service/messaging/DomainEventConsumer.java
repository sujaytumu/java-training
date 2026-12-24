package complete_system_design.analytics_service.messaging;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import complete_system_design.analytics_service.service.AnalyticsStore;

// Consumer group "analytics": its members split the partitions of the three topics between them.
// Start a second instance (--server.port=8124) and watch the partitions being re-assigned (a "rebalance").
@Component
public class DomainEventConsumer {
    private static final Logger log = LoggerFactory.getLogger(DomainEventConsumer.class);

    private final AnalyticsStore store;
    private final ObjectMapper mapper;

    public DomainEventConsumer(AnalyticsStore store, ObjectMapper mapper) {
        this.store = store;
        this.mapper = mapper;
    }

    @KafkaListener(topics = {"employee-events", "leave-events", "payroll-events"}, groupId = "analytics")
    public void onEvent(ConsumerRecord<String, String> rec) {
        log.info("Kafka record topic={} partition={} offset={} key={}", rec.topic(), rec.partition(), rec.offset(), rec.key());

        EventEnvelope e = parse(rec.value()); // bad JSON -> IllegalArgumentException -> straight to the DLT

        if (!store.markFirstTime(e.eventId())) {
            log.info("Duplicate ignored eventId={} type={}", e.eventId(), e.eventType());
            return;
        }
        try {
            store.apply(e);
        } catch (RuntimeException ex) {
            // We already marked the event as processed, but processing failed. Remove the marker,
            // otherwise the retry would look like a duplicate and the event would be lost.
            store.unmark(e.eventId());
            throw ex;
        }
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
