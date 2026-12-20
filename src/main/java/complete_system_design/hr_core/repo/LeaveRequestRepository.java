package complete_system_design.hr_core.repo;

import org.springframework.data.jpa.repository.JpaRepository;
import complete_system_design.hr_core.model.LeaveRequest;
import complete_system_design.hr_core.model.LeaveRequest.LeaveStatus;
import complete_system_design.hr_core.model.LeaveRequest.LeaveType;

import java.time.LocalDate;
import java.util.List;

public interface LeaveRequestRepository extends JpaRepository<LeaveRequest, Long> {
    List<LeaveRequest> findByEmployeeIdOrderByAppliedAtDesc(Long employeeId);

    List<LeaveRequest> findByStatusOrderByAppliedAtAsc(LeaveStatus status);

    List<LeaveRequest> findByEmployeeIdAndStatusAndLeaveTypeAndStartDateLessThanEqualAndEndDateGreaterThanEqual(
            Long employeeId, LeaveStatus status, LeaveType leaveType,
            LocalDate monthEnd, LocalDate monthStart);
}
