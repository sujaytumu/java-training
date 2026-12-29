package week_6.repo;

import org.springframework.data.jpa.repository.JpaRepository;
import week_6.model.Department;

public interface DepartmentRepository extends JpaRepository<Department, Long> {
}