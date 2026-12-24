package complete_system_design.hr_core.controller;

import jakarta.persistence.EntityNotFoundException;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import complete_system_design.hr_core.dto.PayrollInput;
import complete_system_design.hr_core.model.Employee;
import complete_system_design.hr_core.repo.EmployeeRepository;
import complete_system_design.hr_core.service.LeaveService;

import java.time.YearMonth;

// CSD Phase 6: API for OTHER SERVICES, not for users. Protected by the X-Internal-Key header (InternalApiKeyFilter),
// not by a user JWT. Never expose /internal/** through a public gateway.
@RestController
@RequestMapping("/internal/v1")
public class InternalController {
    private final EmployeeRepository employees;
    private final LeaveService leaveService;

    public InternalController(EmployeeRepository employees, LeaveService leaveService) {
        this.employees = employees;
        this.leaveService = leaveService;
    }

    @GetMapping("/employees/{id}/payroll-input")
    public PayrollInput payrollInput(@PathVariable Long id, @RequestParam int year, @RequestParam int month) {
        Employee e = employees.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Employee not found: " + id));
        YearMonth period;
        try {
            period = YearMonth.of(year, month);
        } catch (RuntimeException ex) {
            throw new IllegalArgumentException("Provide a valid year and month");
        }
        return new PayrollInput(e.getId(), e.getName(), e.getSalary(), leaveService.countUnpaidDays(id, period));
    }
}
