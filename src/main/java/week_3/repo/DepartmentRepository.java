package week_3.repo;
import week_3.model.Department;
import org.springframework.data.jpa.repo.JpaRepository;
public interface DepartmentRepository extends JpaRepository<Department,Long>{}