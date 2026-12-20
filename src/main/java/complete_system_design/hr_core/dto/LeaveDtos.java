package complete_system_design.hr_core.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import complete_system_design.hr_core.model.LeaveRequest.LeaveStatus;
import complete_system_design.hr_core.model.LeaveRequest.LeaveType;

import java.time.Instant;
import java.time.LocalDate;

public final class LeaveDtos {
    private LeaveDtos() {
    }

    public record LeaveApplicationRequest(
            @NotNull @Positive Long employeeId,
            @NotNull LocalDate startDate,
            @NotNull LocalDate endDate,
            @NotBlank @Size(max = 500) String reason,
            @NotNull LeaveType leaveType) {
    }

    public record LeaveResponse(
            Long id, Long employeeId, String employeeName, LocalDate startDate,
            LocalDate endDate, String reason, LeaveType leaveType, LeaveStatus status,
            Instant appliedAt, String approvedBy, Instant decisionAt) {
    }
}
