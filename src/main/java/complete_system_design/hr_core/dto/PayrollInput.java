package complete_system_design.hr_core.dto;

import java.math.BigDecimal;

// CSD Phase 6: everything payroll-service needs from hr-core to calculate one month, in ONE call.
// (One coarse call instead of two or three small ones: every network call can fail or be slow.)
public record PayrollInput(Long employeeId, String employeeName, BigDecimal salary, int unpaidLeaveDays) {
}
