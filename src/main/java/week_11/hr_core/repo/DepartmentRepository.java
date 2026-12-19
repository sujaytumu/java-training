package week_11.hr_core.repo;

import org.springframework.data.jpa.repository.JpaRepository;
import week_11.hr_core.model.Department;

public interface DepartmentRepository extends JpaRepository<Department, Long> {
}