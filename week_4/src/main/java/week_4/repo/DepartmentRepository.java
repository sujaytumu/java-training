package week_4.repo;

import org.springframework.data.jpa.repository.JpaRepository;
import week_4.model.Department;

public interface DepartmentRepository extends JpaRepository<Department, Long> {
}