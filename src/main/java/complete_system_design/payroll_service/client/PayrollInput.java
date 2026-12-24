package complete_system_design.payroll_service.client;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.math.BigDecimal;

// What hr-core returns from /internal/v1/employees/{id}/payroll-input.
// This service's OWN copy of the contract; unknown fields are ignored so hr-core can add fields safely.
@JsonIgnoreProperties(ignoreUnknown = true)
public record PayrollInput(Long employeeId, String employeeName, BigDecimal salary, int unpaidLeaveDays) {
}
