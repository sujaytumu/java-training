
package complete_system_design.hr_core.service;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import complete_system_design.hr_core.dto.PayrollDtos.PayrollResponse;
import complete_system_design.hr_core.model.Employee;
import complete_system_design.hr_core.model.LeaveRequest;
import complete_system_design.hr_core.model.LeaveRequest.LeaveStatus;
import complete_system_design.hr_core.model.LeaveRequest.LeaveType;
import complete_system_design.hr_core.model.PayrollRecord;
import complete_system_design.hr_core.repo.EmployeeRepository;
import complete_system_design.hr_core.repo.LeaveRequestRepository;
import complete_system_design.hr_core.repo.PayrollRepository;

import complete_system_design.hr_core.exception.ConflictException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.YearMonth;
import java.util.List;

// CSD Phase 6 (strangler): while app.payroll.local-enabled=true the old in-process payroll keeps working.
// Set it to false once payroll-service (port 8112) is verified, and this code switches off without being deleted.
@ConditionalOnProperty(name = "app.payroll.local-enabled", havingValue = "true", matchIfMissing = true)
@Service
public class PayrollService {

    private final EmployeeRepository employees;
    private final LeaveRequestRepository leaves;
    private final PayrollRepository payroll;
    private final AuditService audit;
    private final NotificationService notifications;
    private final MessagingService messaging;
    private final RedisLock locks;

    public PayrollService(EmployeeRepository employees,
                          LeaveRequestRepository leaves,
                          PayrollRepository payroll,
                          AuditService audit,
                          NotificationService notifications,
                          MessagingService messaging,
                          RedisLock locks) {
        this.employees = employees;
        this.leaves = leaves;
        this.payroll = payroll;
        this.audit = audit;
        this.notifications = notifications;
        this.messaging = messaging;
        this.locks = locks;
    }

    @Transactional
    public PayrollResponse generate(Long employeeId, int year, int month) {

        YearMonth period;

        try {
            period = YearMonth.of(year, month);
        } catch (RuntimeException ex) {
            throw new IllegalArgumentException(
                    "Provide a valid year and month"
            );
        }

        // CSD Phase 2c: only one payroll run per employee + month at a time (Redis lock).
        // The lock opens again only AFTER this transaction commits or rolls back.
        // The unique (employee_id, salary_month) constraint stays the final safety net.
        String lockKey = "lock:payroll:" + employeeId + ":" + period;
        String lockToken = locks.tryLock(lockKey, Duration.ofSeconds(30));
        if (lockToken == null) {
            throw new ConflictException("Payroll is already running for this employee and month");
        }
        locks.releaseAfterTransaction(lockKey, lockToken);

        Employee employee = employees.findById(employeeId)
                .orElseThrow(() ->
                        new EntityNotFoundException(
                                "Employee not found: " + employeeId
                        )
                );

        List<LeaveRequest> unpaidLeaves =
                leaves.findByEmployeeIdAndStatusAndLeaveTypeAndStartDateLessThanEqualAndEndDateGreaterThanEqual(
                        employeeId,
                        LeaveStatus.APPROVED,
                        LeaveType.UNPAID,
                        period.atEndOfMonth(),
                        period.atDay(1)
                );

        java.util.Set<java.time.LocalDate> unpaidLeaveDates =
                new java.util.HashSet<>();

        unpaidLeaves.forEach(leave -> {

            LocalDateRange overlap = new LocalDateRange(
                    leave.getStartDate().isBefore(period.atDay(1))
                            ? period.atDay(1)
                            : leave.getStartDate(),

                    leave.getEndDate().isAfter(period.atEndOfMonth())
                            ? period.atEndOfMonth()
                            : leave.getEndDate()
            );

            overlap.start()
                    .datesUntil(overlap.end().plusDays(1))
                    .forEach(unpaidLeaveDates::add);
        });

        int unpaidDays = unpaidLeaveDates.size();

        BigDecimal gross = employee.getSalary();

        BigDecimal deduction = gross
                .multiply(BigDecimal.valueOf(unpaidDays))
                .divide(
                        BigDecimal.valueOf(period.lengthOfMonth()),
                        2,
                        RoundingMode.HALF_UP
                );

        BigDecimal net = gross.subtract(deduction)
                .max(BigDecimal.ZERO);

        PayrollRecord record =
                payroll.findByEmployeeIdAndSalaryMonth(
                                employeeId,
                                period.toString()
                        )
                        .orElseGet(() ->
                                new PayrollRecord(
                                        employee,
                                        period.toString(),
                                        gross,
                                        unpaidDays,
                                        deduction,
                                        net
                                )
                        );

        record.recalculate(
                period.toString(),
                gross,
                unpaidDays,
                deduction,
                net
        );

        record = payroll.save(record);

        audit.record(
                "PAYROLL_GENERATED",
                "PAYROLL",
                record.getId(),
                "Employee " + employeeId + ", period " + period
        );

        notifications.send(
                "PAYROLL_GENERATED",
                "Payroll generated for employee "
                        + employeeId + " for " + period
        );
        messaging.publishKafka("payroll-events", "PAYROLL:" + record.getId(), "PAYROLL_GENERATED", "PAYROLL", record.getId(), employeeId, "Payroll generated for employee " + employeeId + " for " + period);
        messaging.sendRabbitNotification("PAYROLL_GENERATED", "Payroll generated for employee " + employeeId + " for " + period);

        return map(record);
    }

    @Transactional(readOnly = true)
    public List<PayrollResponse> listForEmployee(Long employeeId) {

        if (!employees.existsById(employeeId)) {
            throw new EntityNotFoundException("Employee not found");
        }

        return payroll
                .findByEmployeeIdOrderBySalaryMonthDesc(employeeId)
                .stream()
                .map(this::map)
                .toList();
    }

    private PayrollResponse map(PayrollRecord record) {

        return new PayrollResponse(
                record.getId(),
                record.getEmployee().getId(),
                record.getEmployee().getName(),
                record.getSalaryMonth(),
                record.getGrossSalary(),
                record.getUnpaidLeaveDays(),
                record.getDeductions(),
                record.getNetSalary(),
                record.getGeneratedAt()
        );
    }

    private record LocalDateRange(
            java.time.LocalDate start,
            java.time.LocalDate end
    ) {
    }
}
