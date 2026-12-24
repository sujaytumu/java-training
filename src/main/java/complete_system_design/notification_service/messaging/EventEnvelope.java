package complete_system_design.notification_service.messaging;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.time.Instant;

// This service keeps ITS OWN copy of the event contract (not shared with hr-core on purpose).
// ignoreUnknown: if hr-core adds a field later, this service keeps working.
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
