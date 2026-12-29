package week_5.repo;

import org.springframework.data.jpa.repository.JpaRepository;
import week_5.model.Department;

public interface DepartmentRepository extends JpaRepository<Department, Long> {
}