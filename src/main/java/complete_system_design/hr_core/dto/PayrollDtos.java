package complete_system_design.hr_core.dto;

import java.math.BigDecimal;
import java.time.Instant;

public final class PayrollDtos {
    private PayrollDtos() {
    }

    public record PayrollResponse(
            Long id, Long employeeId, String employeeName, String yearMonth,
            BigDecimal grossSalary, int unpaidLeaveDays, BigDecimal deductions,
            BigDecimal netSalary, Instant generatedAt) {
    }
}
