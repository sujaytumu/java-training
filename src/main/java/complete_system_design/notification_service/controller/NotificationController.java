package complete_system_design.notification_service.controller;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import complete_system_design.notification_service.repo.NotificationLogRepository;

import java.time.Instant;
import java.util.List;

@RestController
@RequestMapping("/api/v1/notifications")
public class NotificationController {
    private final NotificationLogRepository logs;

    public NotificationController(NotificationLogRepository logs) {
        this.logs = logs;
    }

    public record NotificationView(Long id, String eventId, String eventType, String message,
                                   String channel, String status, String correlationId, Instant createdAt) {
    }

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public List<NotificationView> latest() {
        return logs.findTop50ByOrderByIdDesc().stream()
                .map(n -> new NotificationView(n.getId(), n.getEventId(), n.getEventType(), n.getMessage(),
                        n.getChannel(), n.getStatus(), n.getCorrelationId(), n.getCreatedAt()))
                .toList();
    }
}
