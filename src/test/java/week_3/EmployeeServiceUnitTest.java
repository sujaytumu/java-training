package week_3;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import java.math.BigDecimal;
import java.util.Optional;
import week_3.model.Department;
import week_3.model.Employee;
import week_3.dto.ApiDtos.EmployeeRequest;
import week_3.repo.DepartmentRepository;
import week_3.repo.EmployeeRepository;
import week_3.service.AuditService;
import week_3.service.EmployeeService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;
@ExtendWith(MockitoExtension.class)
class EmployeeServiceUnitTest {
 @Mock EmployeeRepository employees;
 @Mock DepartmentRepository departments;
 @Mock AuditService audit;
 @InjectMocks EmployeeService service;
 @Test void createsEmployeeAndRecordsAudit() {
  Department department=new Department("Engineering");
  Employee employee=new Employee("Asha Rao","asha@example.com",new BigDecimal("65000.00"),department);
  when(employees.existsByEmail("asha@example.com")).thenReturn(false);
  when(departments.findById(1L)).thenReturn(Optional.of(department));
  when(employees.save(any(Employee.class))).thenReturn(employee);
  var result=service.create(new EmployeeRequest("Asha Rao","asha@example.com",new BigDecimal("65000.00"),1L));
  assertEquals("Asha Rao",result.name());
  assertEquals("Engineering",result.departmentName());
  verify(audit).record("CREATED",null);
 }
 @Test void rejectsDuplicateEmailBeforeSaving() {
  when(employees.existsByEmail("asha@example.com")).thenReturn(true);
  assertThrows(IllegalArgumentException.class,()->service.create(new EmployeeRequest("Asha Rao","asha@example.com",new BigDecimal("65000.00"),1L)));
  verify(employees,never()).save(any());
  verifyNoInteractions(departments);
 }
}