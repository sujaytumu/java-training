package complete_system_design.hr_core.repo;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import complete_system_design.hr_core.model.Employee;

//repo, have DB info
public interface EmployeeRepository extends JpaRepository<Employee, Long>, JpaSpecificationExecutor<Employee> {
    //extending jparepo give db operations(save,delete,cnt) at runtime
    //extending japspecific makes filters easy
    boolean existsByEmail(String email);

    java.util.Optional<Employee> findByEmail(String email);

    @Override
    @EntityGraph(attributePaths = "department")//avoids N+1 prblm....no lazy load
    //entitygraph says when u fetched 10 emps, fetch related 10dept also together

    //Foreign Key Constraint (Referential Integrity).
    Page<Employee> findAll(Specification<Employee> spec, Pageable pageable);
}
