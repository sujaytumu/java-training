package week_11.hr_core.dto;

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
