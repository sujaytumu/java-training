package complete_system_design.payroll_service.exception;

// Mapped to HTTP 404.
public class NotFoundException extends RuntimeException {
    public NotFoundException(String message) {
        super(message);
    }
}
