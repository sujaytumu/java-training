package complete_system_design.hr_core.exception;

// CSD Phase 2: the request clashes with the current state (for example payroll already running). Mapped to HTTP 409.
public class ConflictException extends RuntimeException {
    public ConflictException(String message) {
        super(message);
    }
}
