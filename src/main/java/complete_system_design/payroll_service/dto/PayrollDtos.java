package complete_system_design.payroll_service.dto;

import java.math.BigDecimal;
import java.time.Instant;

public final class PayrollDtos {
    private PayrollDtos() {
    }

    // Same JSON contract as hr-core's /api/v1/payroll, so clients do not notice the move.
    public record PayrollResponse(
            Long id, Long employeeId, String employeeName, String yearMonth,
            BigDecimal grossSalary, int unpaidLeaveDays, BigDecimal deductions,
            BigDecimal netSalary, Instant generatedAt) {
    }
}
