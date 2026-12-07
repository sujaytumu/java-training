package week_4.repo;

import org.springframework.data.jpa.repository.JpaRepository;
import week_4.model.Attendance;

import java.util.List;

public interface AttendanceRepository extends JpaRepository<Attendance, Long> {
    List<Attendance> findByEmployeeIdOrderByAttendanceDateDesc(Long employeeId);
}