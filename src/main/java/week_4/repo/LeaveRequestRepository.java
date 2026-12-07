package week_4.repo;

import org.springframework.data.jpa.repository.JpaRepository;
import week_4.model.LeaveRequest;
import week_4.model.LeaveRequest.LeaveStatus;
import week_4.model.LeaveRequest.LeaveType;

import java.time.LocalDate;
import java.util.List;

public interface LeaveRequestRepository extends JpaRepository<LeaveRequest, Long> {
    List<LeaveRequest> findByEmployeeIdOrderByAppliedAtDesc(Long employeeId);

    List<LeaveRequest> findByStatusOrderByAppliedAtAsc(LeaveStatus status);

    List<LeaveRequest> findByEmployeeIdAndStatusAndLeaveTypeAndStartDateLessThanEqualAndEndDateGreaterThanEqual(
            Long employeeId, LeaveStatus status, LeaveType leaveType,
            LocalDate monthEnd, LocalDate monthStart);
}
