
package complete_system_design.hr_core.service;

import jakarta.persistence.EntityNotFoundException;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import complete_system_design.hr_core.dto.ApiDtos.EmployeeRequest;
import complete_system_design.hr_core.dto.ApiDtos.EmployeeResponse;
import complete_system_design.hr_core.model.Department;
import complete_system_design.hr_core.model.Employee;
import complete_system_design.hr_core.repo.DepartmentRepository;
import complete_system_design.hr_core.repo.EmployeeRepository;
import complete_system_design.hr_core.repo.EmployeeSpecifications;

import java.util.Set;

@Service//makes class as spring bean
public class EmployeeService {
    //allowed ones only can be sorted, not all
    private static final Set<String> SORT = Set.of("name", "salary", "email", "id");
    private final EmployeeRepository employees;
    private final DepartmentRepository departments;
    private final AuditService audit;
    private final MessagingService messaging;

    //DI
    public EmployeeService(EmployeeRepository e, DepartmentRepository d, AuditService a, MessagingService messaging) {
        employees = e;
        departments = d;
        audit = a;
        this.messaging = messaging;
    }

    //a)post
    @Transactional//until end, all should happen, else @Tran rollback
    @CacheEvict(cacheNames = "employees", allEntries = true)
    public EmployeeResponse create(EmployeeRequest r) {
        //removes duplicates
        String email = r.email().trim().toLowerCase();
        //email already there
        if (employees.existsByEmail(email)) throw new IllegalArgumentException("Email already registered");
        //employee shouldn't go dept that not exist
        Department d = departments.findById(r.departmentId()).orElseThrow(() -> new EntityNotFoundException("Department not found"));

        Employee e = employees.save(new Employee(r.name().trim(), email, r.salary(), d));
        //audit logging, "create" event recorded(info stored in audit-logs table
        audit.record("CREATED", e.getId());
        messaging.publishKafka("employee-events", "EMPLOYEE:" + e.getId(), "EMPLOYEE_CREATED", "EMPLOYEE", e.getId(), "Employee " + e.getName() + " created");
        return map(e);
    }

    //b)get
    @Transactional(readOnly = true, isolation = Isolation.READ_COMMITTED)
    //only to read data...
    // isolation READ_COMMITTED makes sure B reads A only after A have commit chnages...avoids dirty read
    public Page<EmployeeResponse> list(String name, Long dept, int page, int size, String sortBy, String dir) {
        if (page < 0 || size < 1 || size > 100) throw new IllegalArgumentException("page >= 0 and size must be 1..100");
        if (!SORT.contains(sortBy)) throw new IllegalArgumentException("Unsupported sort field");
        Sort sort = "desc".equalsIgnoreCase(dir) ? Sort.by(sortBy).descending() : Sort.by(sortBy).ascending();
        //JPA spec helps to filter less by saying DB condn
        //EmpSpecif repo class
        Specification<Employee> spec = EmployeeSpecifications.nameContains(name)
                .and(EmployeeSpecifications.departmentIs(dept));
        //JPA combines specif and pagination..pagereq builds
        return employees.findAll(spec, PageRequest.of(page, size, sort)).map(this::map);
    }
    //b)get
    @Transactional(readOnly = true)
    //caching only particular id(not ALL emp)
    @Cacheable(cacheNames = "employees", key = "#id")
    public EmployeeResponse get(Long id) {
        //.map(this::map) : emp when there
        return employees.findById(id).map(this::map).orElseThrow(() -> new EntityNotFoundException("Employee not found: " + id));
    }

    //c)put
    @Transactional
    @CacheEvict(cacheNames = "employees", key = "#id")
    public EmployeeResponse replace(Long id, EmployeeRequest r) {
        Employee e = employees.findById(id).orElseThrow(() -> new EntityNotFoundException("Employee not found: " + id));
        Department d = departments.findById(r.departmentId()).orElseThrow(() -> new EntityNotFoundException("Department not found"));
        String email = r.email().trim().toLowerCase();
        if (!e.getEmail().equalsIgnoreCase(email) && employees.existsByEmail(email))
            throw new IllegalArgumentException("Email already registered");
        e.replace(r.name().trim(), email, r.salary(), d);
        //flush synchronizes pending data changes in db immediately
        //Dirty Checking: Hibernate starts track this object inside its Persistence Context
        e = employees.saveAndFlush(e);// (pc=detect changes in db).
        //imp crud events stores in audit
        audit.record("UPDATED", e.getId());
        messaging.publishKafka("employee-events", "EMPLOYEE:" + e.getId(), "EMPLOYEE_UPDATED", "EMPLOYEE", e.getId(), "Employee " + e.getName() + " updated");
        return map(e);
    }
    //d)delete
    @Transactional
    @CacheEvict(cacheNames = "employees", key = "#id")
    public void delete(Long id) {
        Employee e = employees.findById(id).orElseThrow(() -> new EntityNotFoundException("Employee not found: " + id));
        employees.delete(e);
        audit.record("DELETED", id);
        messaging.publishKafka("employee-events", "EMPLOYEE:" + id, "EMPLOYEE_DELETED", "EMPLOYEE", id, "Employee " + id + " deleted");
    }
    //Mapping b/w emp & dept
    //b/w api resp & db...convert entity to dto
    private EmployeeResponse map(Employee e) {
        return new EmployeeResponse(e.getId(), e.getName(), e.getEmail(), e.getSalary(), e.getDepartment().getId(), e.getDepartment().getName(), e.getVersion());
    }
}
