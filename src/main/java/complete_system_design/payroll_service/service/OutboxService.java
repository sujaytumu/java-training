package complete_system_design.payroll_service.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import complete_system_design.payroll_service.model.OutboxEvent;
import complete_system_design.payroll_service.model.OutboxEvent.Target;
import complete_system_design.payroll_service.repo.OutboxRepository;

// writes and updates outbox rows.
// It is a separate bean on purpose: OutboxPublisher calls markSent / markFailure THROUGH this bean's Spring proxy,
// so each call gets its own small transaction (a call inside the same class would skip the proxy).
@Service
public class OutboxService {
    private final OutboxRepository repo;
    private final int maxAttempts;

    public OutboxService(OutboxRepository repo, @Value("${app.outbox.max-attempts:10}") int maxAttempts) {
        this.repo = repo;
        this.maxAttempts = maxAttempts;
    }

    // MANDATORY = must run inside the caller's transaction, otherwise Spring throws.
    // That is the whole point: the outbox row commits (or rolls back) together with the business data.
    @Transactional(propagation = Propagation.MANDATORY)
    public void add(Target target, String destination, String routingKey, String eventId, String payload) {
        repo.save(new OutboxEvent(eventId, target, destination, routingKey, payload));
    }

    @Transactional
    public void markSent(Long id) {
        repo.findById(id).ifPresent(OutboxEvent::markSent);
    }

    @Transactional
    public void markFailure(Long id, String error) {
        repo.findById(id).ifPresent(e -> e.recordFailure(error, maxAttempts));
    }
}
