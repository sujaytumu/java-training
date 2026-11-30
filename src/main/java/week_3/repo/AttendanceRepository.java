package week_3.repo;
import week_3.model.Attendance;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
public interface AttendanceRepository extends JpaRepository<Attendance,Long>{
 List<Attendance> findByEmployeeIdOrderByAttendanceDateDesc(Long employeeId);
}