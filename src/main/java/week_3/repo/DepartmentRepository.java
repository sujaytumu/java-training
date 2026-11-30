package week_3.repo;

import org.springframework.data.jpa.repository.JpaRepository;
import week_3.model.Department;

public interface DepartmentRepository extends JpaRepository<Department, Long> {
}