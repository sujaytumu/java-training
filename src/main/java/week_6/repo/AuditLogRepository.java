package week_6.repo;

import org.springframework.data.jpa.repository.JpaRepository;
import week_6.model.AuditLog;

public interface AuditLogRepository extends JpaRepository<AuditLog, Long> {
}
