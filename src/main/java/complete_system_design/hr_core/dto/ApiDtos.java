package complete_system_design.hr_core.dto;

//all annotation constraints(dec,+ve,notnull
import jakarta.validation.constraints.*;
import complete_system_design.hr_core.model.Attendance.Status;

import java.math.BigDecimal;
import java.time.LocalDate;

public final class ApiDtos {
    private ApiDtos() {
    }

    //dto validn & security config after postman sends req, & before contorller receives http req
    public record EmployeeRequest(@NotBlank @Size(max = 100) String name, @NotBlank @Email String email,
                                  @NotNull @DecimalMin("0.01") @Digits(integer = 10, fraction = 2) BigDecimal salary,
                                  @NotNull @Positive Long departmentId) {
    }//emp.name()
    //dot validn just to accept vars typed in req,not deep validn
    public record EmployeeResponse(Long id, String name, String email, BigDecimal salary, Long departmentId,
                                   String departmentName, long version) {
    }

    public record DepartmentRequest(@NotBlank @Size(max = 80) String name) {
    }

    public record DepartmentResponse(Long id, String name) {
    }

    public record AttendanceRequest(@NotNull @Positive Long employeeId, @NotNull LocalDate attendanceDate,
                                    @NotNull Status status) {
    }

    public record AttendanceResponse(Long id, Long employeeId, LocalDate attendanceDate, Status status) {
    }

    public record LoginRequest(@NotBlank String username, @NotBlank String password) {
    }

    public record TokenResponse(String accessToken, String tokenType) {
    }
}