package complete_system_design.payroll_service.controller;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import complete_system_design.payroll_service.model.OutboxEvent;
import complete_system_design.payroll_service.repo.OutboxRepository;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

// read-only view of the outbox, so you can watch rows go PENDING -> SENT without writing SQL.
@RestController
@RequestMapping("/api/v1/outbox")
public class OutboxController {
    private final OutboxRepository repo;

    public OutboxController(OutboxRepository repo) {
        this.repo = repo;
    }

    public record OutboxView(Long id, String eventId, String target, String destination, String status,
                             int attempts, String lastError, Instant createdAt, Instant sentAt) {
    }

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public Map<String, Object> recent() {
        List<OutboxView> last = repo.findTop20ByOrderByIdDesc().stream()
                .map(e -> new OutboxView(e.getId(), e.getEventId(), e.getTarget().name(), e.getDestination(),
                        e.getStatus().name(), e.getAttempts(), e.getLastError(), e.getCreatedAt(), e.getSentAt()))
                .toList();
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("pending", repo.countByStatus(OutboxEvent.Status.PENDING));
        out.put("sent", repo.countByStatus(OutboxEvent.Status.SENT));
        out.put("failed", repo.countByStatus(OutboxEvent.Status.FAILED));
        out.put("latest", last);
        return out;
    }
}
