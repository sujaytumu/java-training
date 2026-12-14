package week_5.repo;

import org.springframework.data.jpa.repository.JpaRepository;
import week_5.model.Attendance;

import java.util.List;

public interface AttendanceRepository extends JpaRepository<Attendance, Long> {
    List<Attendance> findByEmployeeIdOrderByAttendanceDateDesc(Long employeeId);
}