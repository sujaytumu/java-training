package complete_system_design.payroll_service.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;
import complete_system_design.payroll_service.client.HrCoreClient;
import complete_system_design.payroll_service.client.PayrollInput;
import complete_system_design.payroll_service.dto.PayrollDtos.PayrollResponse;
import complete_system_design.payroll_service.exception.ConflictException;
import complete_system_design.payroll_service.model.PayrollRecord;
import complete_system_design.payroll_service.repo.PayrollRepository;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.YearMonth;
import java.util.List;

// The payroll maths is EXACTLY the one from hr-core (gross x unpaidDays / daysInMonth, HALF_UP, never below zero).
// What changed is where the INPUT comes from: not from local tables, but from hr-core over REST.
@Service
public class PayrollService {

    private final PayrollRepository payroll;
    private final HrCoreClient hrCore;
    private final RedisLock locks;
    private final MessagingService messaging;
    private final TransactionTemplate tx;

    public PayrollService(PayrollRepository payroll, HrCoreClient hrCore, RedisLock locks,
                          MessagingService messaging, TransactionTemplate tx) {
        this.payroll = payroll;
        this.hrCore = hrCore;
        this.locks = locks;
        this.messaging = messaging;
        this.tx = tx;
    }

    // NOT @Transactional on purpose:
    //  - the REST call to hr-core can take seconds; we must not hold a database connection while waiting for it
    //  - the lock must stay closed until the database commit is finished
    // So: lock -> REST call -> small transaction (TransactionTemplate) -> release lock in finally.
    public PayrollResponse generate(Long employeeId, int year, int month) {
        YearMonth period;
        try {
            period = YearMonth.of(year, month);
        } catch (RuntimeException ex) {
            throw new IllegalArgumentException("Provide a valid year and month");
        }

        String lockKey = "lock:payroll:" + employeeId + ":" + period;
        String lockToken = locks.tryLock(lockKey, Duration.ofSeconds(30));
        if (lockToken == null) {
            throw new ConflictException("Payroll is already running for this employee and month");
        }
        try {
            PayrollInput input = hrCore.payrollInput(employeeId, period); // 404 / 503 are raised here
            return tx.execute(status -> save(input, period));
        } finally {
            // tx.execute has fully committed (or rolled back) by now, so it is safe to open the lock again.
            locks.release(lockKey, lockToken);
        }
    }

    private PayrollResponse save(PayrollInput input, YearMonth period) {
        BigDecimal gross = input.salary();
        int unpaidDays = input.unpaidLeaveDays();

        BigDecimal deduction = gross
                .multiply(BigDecimal.valueOf(unpaidDays))
                .divide(BigDecimal.valueOf(period.lengthOfMonth()), 2, RoundingMode.HALF_UP);
        BigDecimal net = gross.subtract(deduction).max(BigDecimal.ZERO);

        // Running it again for the same month updates the same row (unique employee_id + salary_month).
        PayrollRecord record = payroll.findByEmployeeIdAndSalaryMonth(input.employeeId(), period.toString())
                .orElseGet(() -> new PayrollRecord(input.employeeId(), input.employeeName(), period.toString(),
                        gross, unpaidDays, deduction, net));
        record.recalculate(input.employeeName(), period.toString(), gross, unpaidDays, deduction, net);
        record = payroll.save(record);

        String text = "Payroll generated for employee " + input.employeeId() + " for " + period;
        messaging.publishKafka("payroll-events", "PAYROLL:" + record.getId(), "PAYROLL_GENERATED",
                "PAYROLL", record.getId(), input.employeeId(), text);
        messaging.sendRabbitNotification("PAYROLL_GENERATED", text, input.employeeId());

        return map(record);
    }

    // No employee existence check here: this service does not own employees. An unknown id simply has no rows.
    @Transactional(readOnly = true)
    public List<PayrollResponse> listForEmployee(Long employeeId) {
        return payroll.findByEmployeeIdOrderBySalaryMonthDesc(employeeId).stream().map(this::map).toList();
    }

    private PayrollResponse map(PayrollRecord r) {
        return new PayrollResponse(r.getId(), r.getEmployeeId(), r.getEmployeeName(), r.getSalaryMonth(),
                r.getGrossSalary(), r.getUnpaidLeaveDays(), r.getDeductions(), r.getNetSalary(), r.getGeneratedAt());
    }
}
