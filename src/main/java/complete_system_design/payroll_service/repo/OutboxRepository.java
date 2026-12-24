package complete_system_design.payroll_service.repo;

import org.springframework.data.jpa.repository.JpaRepository;
import complete_system_design.payroll_service.model.OutboxEvent;

import java.util.List;

public interface OutboxRepository extends JpaRepository<OutboxEvent, Long> {
    // oldest first, so events leave in the order they were created
    List<OutboxEvent> findTop50ByStatusOrderByIdAsc(OutboxEvent.Status status);

    List<OutboxEvent> findTop20ByOrderByIdDesc();

    long countByStatus(OutboxEvent.Status status);
}
