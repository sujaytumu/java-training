package complete_system_design.hr_core.controller;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import complete_system_design.hr_core.dto.PayrollDtos.PayrollResponse;
import complete_system_design.hr_core.service.PayrollService;

import java.util.List;

// CSD Phase 6 (strangler): while app.payroll.local-enabled=true the old in-process payroll keeps working.
// Set it to false once payroll-service (port 8112) is verified, and this code switches off without being deleted.
@ConditionalOnProperty(name = "app.payroll.local-enabled", havingValue = "true", matchIfMissing = true)
@RestController
@RequestMapping("/api/v1/payroll")
@PreAuthorize("hasRole('ADMIN')")
public class PayrollController {
    private final PayrollService service;

    public PayrollController(PayrollService service) {
        this.service = service;
    }

    @PostMapping("/generate")
    public PayrollResponse generate(@RequestParam Long employeeId,
                                    @RequestParam int year,
                                    @RequestParam int month) {
        return service.generate(employeeId, year, month);
    }

    @GetMapping("/employee/{employeeId}")
    public List<PayrollResponse> listForEmployee(@PathVariable Long employeeId) {
        return service.listForEmployee(employeeId);
    }
}
