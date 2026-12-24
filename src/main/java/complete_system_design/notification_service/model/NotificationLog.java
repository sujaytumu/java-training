package complete_system_design.notification_service.model;

import jakarta.persistence.*;

import java.time.Instant;

@Entity
@Table(name = "notification_log", uniqueConstraints = @UniqueConstraint(columnNames = {"event_id"}))
public class NotificationLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "event_id", nullable = false, length = 36)
    private String eventId;

    @Column(name = "event_type", nullable = false, length = 60)
    private String eventType;

    @Column(length = 500)
    private String message;

    @Column(nullable = false, length = 20)
    private String channel;

    @Column(nullable = false, length = 20)
    private String status;

    @Column(name = "correlation_id", length = 64)
    private String correlationId;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected NotificationLog() {
    }

    public NotificationLog(String eventId, String eventType, String message, String channel,
                           String status, String correlationId) {
        this.eventId = eventId;
        this.eventType = eventType;
        this.message = message == null ? null : message.substring(0, Math.min(message.length(), 500));
        this.channel = channel;
        this.status = status;
        this.correlationId = correlationId;
        this.createdAt = Instant.now();
    }

    public Long getId() { return id; }
    public String getEventId() { return eventId; }
    public String getEventType() { return eventType; }
    public String getMessage() { return message; }
    public String getChannel() { return channel; }
    public String getStatus() { return status; }
    public String getCorrelationId() { return correlationId; }
    public Instant getCreatedAt() { return createdAt; }
}
