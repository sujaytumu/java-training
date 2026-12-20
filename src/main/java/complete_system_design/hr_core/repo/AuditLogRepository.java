package complete_system_design.hr_core.repo;

import org.springframework.data.jpa.repository.JpaRepository;
import complete_system_design.hr_core.model.AuditLog;

public interface AuditLogRepository extends JpaRepository<AuditLog, Long> {
}
