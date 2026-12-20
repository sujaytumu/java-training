package complete_system_design.hr_core.model;

import jakarta.persistence.*;

import java.time.Instant;

// CSD Phase 3: one row = one message waiting to be sent to a broker.
@Entity
@Table(name = "outbox_events")
public class OutboxEvent {

    public enum Target { KAFKA, RABBIT }

    public enum Status { PENDING, SENT, FAILED }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "event_id", nullable = false, length = 36)
    private String eventId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private Target target;

    @Column(nullable = false, length = 120)
    private String destination;

    @Column(name = "routing_key", length = 120)
    private String routingKey;

    @Column(nullable = false, length = 4000)
    private String payload;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private Status status;

    @Column(nullable = false)
    private int attempts;

    @Column(name = "last_error", length = 500)
    private String lastError;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "sent_at")
    private Instant sentAt;

    protected OutboxEvent() {
        // for JPA
    }

    public OutboxEvent(String eventId, Target target, String destination, String routingKey, String payload) {
        this.eventId = eventId;
        this.target = target;
        this.destination = destination;
        this.routingKey = routingKey;
        this.payload = payload;
        this.status = Status.PENDING;
        this.attempts = 0;
        this.createdAt = Instant.now();
    }

    public void markSent() {
        this.status = Status.SENT;
        this.sentAt = Instant.now();
        this.lastError = null;
    }

    // After maxAttempts the row is parked as FAILED so a human can look at it (it stops retrying).
    public void recordFailure(String error, int maxAttempts) {
        this.attempts++;
        this.lastError = error == null ? null : error.substring(0, Math.min(error.length(), 500));
        if (this.attempts >= maxAttempts) {
            this.status = Status.FAILED;
        }
    }

    public Long getId() { return id; }
    public String getEventId() { return eventId; }
    public Target getTarget() { return target; }
    public String getDestination() { return destination; }
    public String getRoutingKey() { return routingKey; }
    public String getPayload() { return payload; }
    public Status getStatus() { return status; }
    public int getAttempts() { return attempts; }
    public String getLastError() { return lastError; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getSentAt() { return sentAt; }
}
