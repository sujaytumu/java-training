package complete_system_design.hr_core.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import complete_system_design.hr_core.model.AuditLog;
import complete_system_design.hr_core.repo.AuditLogRepository;

@Service
public class AuditService {
    private static final Logger log = LoggerFactory.getLogger(AuditService.class);
    private final AuditLogRepository repository;

    public AuditService(AuditLogRepository repository) {
        this.repository = repository;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void record(String action, Long id) {
        record(action, "EMPLOYEE", id, null);
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void record(String action, String entityType, Long entityId, String details) {
        log.info("AUDIT {} {}={} {}", action, entityType, entityId, details);
        repository.save(new AuditLog(action, entityType, entityId, details));
    }
}
