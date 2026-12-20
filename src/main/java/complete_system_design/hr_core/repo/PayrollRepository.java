
package complete_system_design.hr_core.repo;

import org.springframework.data.jpa.repository.JpaRepository;
import complete_system_design.hr_core.model.PayrollRecord;

import java.util.List;
import java.util.Optional;

public interface PayrollRepository extends JpaRepository<PayrollRecord, Long> {

    Optional<PayrollRecord> findByEmployeeIdAndSalaryMonth(
            Long employeeId, String salaryMonth);

    List<PayrollRecord> findByEmployeeIdOrderBySalaryMonthDesc(
            Long employeeId);
}
