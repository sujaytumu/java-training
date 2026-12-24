package complete_system_design.notification_service.repo;

import org.springframework.data.jpa.repository.JpaRepository;
import complete_system_design.notification_service.model.NotificationLog;

import java.util.List;

public interface NotificationLogRepository extends JpaRepository<NotificationLog, Long> {
    boolean existsByEventId(String eventId);

    List<NotificationLog> findTop50ByOrderByIdDesc();
}
