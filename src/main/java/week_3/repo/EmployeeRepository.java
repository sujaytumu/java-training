package week_3.repo;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import week_3.model.Employee;

//repo, have DB info
public interface EmployeeRepository extends JpaRepository<Employee, Long>, JpaSpecificationExecutor<Employee> {
    //extending jparepo give db operations(save,delete,cnt) at runtime
    //extending japspecific makes filters easy
    boolean existsByEmail(String email);

    @Override
    @EntityGraph(attributePaths = "department")//avoids N+1 prblm....no lazy load(10e+10d)

     // Returns the results as a Page containing employee records.
    Page<Employee> findAll(Specification<Employee> spec, Pageable pageable);
}
