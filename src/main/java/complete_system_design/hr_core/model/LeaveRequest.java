package complete_system_design.hr_core.model;

import jakarta.persistence.*;
import java.time.Instant;
import java.time.LocalDate;

@Entity
@Table(name = "leave_requests")
public class LeaveRequest {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "employee_id", nullable = false)
    private Employee employee;

    @Column(name = "start_date", nullable = false)
    private LocalDate startDate;

    @Column(name = "end_date", nullable = false)
    private LocalDate endDate;

    @Column(nullable = false, length = 500)
    private String reason;

    @Enumerated(EnumType.STRING)
    @Column(name = "leave_type", nullable = false, length = 16)
    private LeaveType leaveType;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private LeaveStatus status;

    @Column(name = "applied_at", nullable = false)
    private Instant appliedAt;

    @Column(name = "approved_by", length = 120)
    private String approvedBy;

    @Column(name = "decision_at")
    private Instant decisionAt;

    protected LeaveRequest() {
    }

    public LeaveRequest(Employee employee, LocalDate startDate, LocalDate endDate,
                        String reason, LeaveType leaveType) {
        this.employee = employee;
        this.startDate = startDate;
        this.endDate = endDate;
        this.reason = reason;
        this.leaveType = leaveType;
        this.status = LeaveStatus.PENDING;
        this.appliedAt = Instant.now();
    }

    public void decide(LeaveStatus status, String approvedBy) {
        if (this.status != LeaveStatus.PENDING) {
            throw new IllegalArgumentException("Only pending leave requests can be decided");
        }
        if (status == LeaveStatus.PENDING) {
            throw new IllegalArgumentException("Decision must be APPROVED or REJECTED");
        }
        this.status = status;
        this.approvedBy = approvedBy;
        this.decisionAt = Instant.now();
    }

    public Long getId() { return id; }
    public Employee getEmployee() { return employee; }
    public LocalDate getStartDate() { return startDate; }
    public LocalDate getEndDate() { return endDate; }
    public String getReason() { return reason; }
    public LeaveType getLeaveType() { return leaveType; }
    public LeaveStatus getStatus() { return status; }
    public Instant getAppliedAt() { return appliedAt; }
    public String getApprovedBy() { return approvedBy; }
    public Instant getDecisionAt() { return decisionAt; }

    public enum LeaveType { PAID, UNPAID }
    public enum LeaveStatus { PENDING, APPROVED, REJECTED }
}
