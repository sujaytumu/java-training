
package week_5.repo;

import org.springframework.data.jpa.repository.JpaRepository;
import week_5.model.PayrollRecord;

import java.util.List;
import java.util.Optional;

public interface PayrollRepository extends JpaRepository<PayrollRecord, Long> {

    Optional<PayrollRecord> findByEmployeeIdAndSalaryMonth(
            Long employeeId, String salaryMonth);

    List<PayrollRecord> findByEmployeeIdOrderBySalaryMonthDesc(
            Long employeeId);
}
