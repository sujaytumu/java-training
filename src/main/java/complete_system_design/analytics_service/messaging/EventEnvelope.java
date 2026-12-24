package complete_system_design.analytics_service.messaging;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.time.Instant;

// This service keeps ITS OWN copy of the event contract (not shared with hr-core on purpose).
@JsonIgnoreProperties(ignoreUnknown = true)
public record EventEnvelope(
        String eventId,
        String eventType,
        int schemaVersion,
        String aggregateType,
        Long aggregateId,
        Long employeeId,
        String message,
        String correlationId,
        Instant occurredAt) {
}
