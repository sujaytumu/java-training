package week_11.hr_core.service;

import jakarta.persistence.EntityNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import week_11.hr_core.dto.LeaveDtos.LeaveApplicationRequest;
import week_11.hr_core.dto.LeaveDtos.LeaveResponse;
import week_11.hr_core.model.Employee;
import week_11.hr_core.model.LeaveRequest;
import week_11.hr_core.model.LeaveRequest.LeaveStatus;
import week_11.hr_core.repo.EmployeeRepository;
import week_11.hr_core.repo.LeaveRequestRepository;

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
        messaging.publishKafka("leave-events", "LEAVE:" + leave.getId(), "LEAVE_APPLIED", "LEAVE", leave.getId(), "Leave request submitted for employee " + employee.getId());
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
        messaging.publishKafka("leave-events", "LEAVE:" + id, "LEAVE_" + status, "LEAVE", id, "Leave request " + id + " was " + status);
        messaging.sendRabbitNotification("LEAVE_" + status, "Leave request " + id + " was " + status);
        return map(leave);
    }

    private LeaveResponse map(LeaveRequest leave) {
        return new LeaveResponse(leave.getId(), leave.getEmployee().getId(),
                leave.getEmployee().getName(), leave.getStartDate(), leave.getEndDate(),
                leave.getReason(), leave.getLeaveType(), leave.getStatus(),
                leave.getAppliedAt(), leave.getApprovedBy(), leave.getDecisionAt());
    }
}
