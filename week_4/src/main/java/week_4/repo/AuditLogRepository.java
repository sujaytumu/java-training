package week_4.repo;

import org.springframework.data.jpa.repository.JpaRepository;
import week_4.model.AuditLog;

public interface AuditLogRepository extends JpaRepository<AuditLog, Long> {
}
