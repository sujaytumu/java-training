package week_11.hr_core.repo;

import org.springframework.data.jpa.repository.JpaRepository;
import week_11.hr_core.model.Attendance;

import java.util.List;

public interface AttendanceRepository extends JpaRepository<Attendance, Long> {
    List<Attendance> findByEmployeeIdOrderByAttendanceDateDesc(Long employeeId);
}