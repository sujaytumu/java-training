package complete_system_design.hr_core.repo;

import org.springframework.data.jpa.repository.JpaRepository;
import complete_system_design.hr_core.model.Attendance;

import java.util.List;

public interface AttendanceRepository extends JpaRepository<Attendance, Long> {
    List<Attendance> findByEmployeeIdOrderByAttendanceDateDesc(Long employeeId);
}