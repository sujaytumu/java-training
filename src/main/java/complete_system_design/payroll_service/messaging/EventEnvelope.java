package complete_system_design.payroll_service.messaging;

import java.time.Instant;

// CSD Phase 3: the ONE event shape used by every service (each service keeps its own copy of this record on purpose).
// Week 5 used HrEvent (6 fields). Consumers must ignore unknown fields so old and new services can run together.
public record EventEnvelope(
        String eventId,        // UUID, used for idempotency in consumers
        String eventType,      // LEAVE_APPLIED, PAYROLL_GENERATED ...
        int schemaVersion,     // 1; bump when the shape changes
        String aggregateType,  // EMPLOYEE, LEAVE, PAYROLL
        Long aggregateId,      // 12
        Long employeeId,       // who it is about (may be null)
        String message,        // human readable text
        String correlationId,  // same id across all services for one user action
        Instant occurredAt) {
}
