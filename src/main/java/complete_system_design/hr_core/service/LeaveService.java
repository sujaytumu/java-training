package complete_system_design.hr_core.service;

import jakarta.persistence.EntityNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import complete_system_design.hr_core.dto.LeaveDtos.LeaveApplicationRequest;
import complete_system_design.hr_core.dto.LeaveDtos.LeaveResponse;
import complete_system_design.hr_core.model.Employee;
import complete_system_design.hr_core.model.LeaveRequest;
import complete_system_design.hr_core.model.LeaveRequest.LeaveStatus;
import complete_system_design.hr_core.repo.EmployeeRepository;
import complete_system_design.hr_core.repo.LeaveRequestRepository;

import java.time.LocalDate;
import java.util.List;

@Service
public class LeaveService {
    private final LeaveRequestRepository leaves;
    private final EmployeeRepository employees;
    private final AuditService audit;
    private final NotificationService notifications;
    private final MessagingService messaging;

    public LeaveService(LeaveRequestRepository leaves, EmployeeRepository employees,
                        AuditService audit, NotificationService notifications, MessagingService messaging) {
        this.leaves = leaves;
        this.employees = employees;
        this.audit = audit;
        this.notifications = notifications;
        this.messaging = messaging;
    }

    @Transactional
    public LeaveResponse apply(LeaveApplicationRequest request) {
        if (request.endDate().isBefore(request.startDate())) {
            throw new IllegalArgumentException("endDate must be on or after startDate");
        }
        Employee employee = employees.findById(request.employeeId())
                .orElseThrow(() -> new EntityNotFoundException("Employee not found"));
        LeaveRequest leave = leaves.save(new LeaveRequest(employee, request.startDate(),
                request.endDate(), request.reason().trim(), request.leaveType()));
        audit.record("LEAVE_APPLIED", "LEAVE", leave.getId(), "Employee " + employee.getId());
        notifications.send("LEAVE_APPLIED", "Leave request " + leave.getId()
                + " submitted for employee " + employee.getId());
        messaging.publishKafka("leave-events", "LEAVE:" + leave.getId(), "LEAVE_APPLIED", "LEAVE", leave.getId(), employee.getId(), "Leave request submitted for employee " + employee.getId());
        messaging.sendRabbitNotification("LEAVE_APPLIED", "Leave request " + leave.getId() + " submitted for employee " + employee.getId());
        return map(leave);
    }

    @Transactional(readOnly = true)
    public List<LeaveResponse> listForEmployee(Long employeeId) {
        if (!employees.existsById(employeeId)) {
            throw new EntityNotFoundException("Employee not found");
        }
        return leaves.findByEmployeeIdOrderByAppliedAtDesc(employeeId).stream()
                .map(this::map).toList();
    }

    @Transactional(readOnly = true)
    public List<LeaveResponse> pending() {
        return leaves.findByStatusOrderByAppliedAtAsc(LeaveStatus.PENDING).stream()
                .map(this::map).toList();
    }

    @Transactional
    public LeaveResponse decide(Long id, boolean approve, String actor) {
        LeaveRequest leave = leaves.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Leave request not found: " + id));
        LeaveStatus status = approve ? LeaveStatus.APPROVED : LeaveStatus.REJECTED;
        leave.decide(status, actor);
        audit.record("LEAVE_" + status, "LEAVE", id, "Decision by " + actor);
        notifications.send("LEAVE_" + status, "Leave request " + id + " was " + status);
        messaging.publishKafka("leave-events", "LEAVE:" + id, "LEAVE_" + status, "LEAVE", id, leave.getEmployee().getId(), "Leave request " + id + " was " + status);
        messaging.sendRabbitNotification("LEAVE_" + status, "Leave request " + id + " was " + status);
        return map(leave);
    }

    private LeaveResponse map(LeaveRequest leave) {
        return new LeaveResponse(leave.getId(), leave.getEmployee().getId(),
                leave.getEmployee().getName(), leave.getStartDate(), leave.getEndDate(),
                leave.getReason(), leave.getLeaveType(), leave.getStatus(),
                leave.getAppliedAt(), leave.getApprovedBy(), leave.getDecisionAt());
    }

    // CSD Phase 6: counts the approved UNPAID leave days that fall inside one month.
    // Same logic as PayrollService.generate (clip each leave to the month, count each date once).
    // payroll-service asks for this number over REST, because it cannot read hr-core's tables.
    @Transactional(readOnly = true)
    public int countUnpaidDays(Long employeeId, java.time.YearMonth period) {
        List<LeaveRequest> unpaid =
                leaves.findByEmployeeIdAndStatusAndLeaveTypeAndStartDateLessThanEqualAndEndDateGreaterThanEqual(
                        employeeId, LeaveStatus.APPROVED, LeaveRequest.LeaveType.UNPAID,
                        period.atEndOfMonth(), period.atDay(1));

        java.util.Set<LocalDate> dates = new java.util.HashSet<>();
        for (LeaveRequest leave : unpaid) {
            LocalDate start = leave.getStartDate().isBefore(period.atDay(1)) ? period.atDay(1) : leave.getStartDate();
            LocalDate end = leave.getEndDate().isAfter(period.atEndOfMonth()) ? period.atEndOfMonth() : leave.getEndDate();
            start.datesUntil(end.plusDays(1)).forEach(dates::add);
        }
        return dates.size();
    }
}
