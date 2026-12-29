package week_5.repo;

import org.springframework.data.jpa.repository.JpaRepository;
import week_5.model.AuditLog;

public interface AuditLogRepository extends JpaRepository<AuditLog, Long> {
}
