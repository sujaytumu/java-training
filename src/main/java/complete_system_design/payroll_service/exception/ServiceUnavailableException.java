package complete_system_design.payroll_service.exception;

// Another service we depend on (hr-core) did not answer in time or failed. Mapped to HTTP 503.
public class ServiceUnavailableException extends RuntimeException {
    public ServiceUnavailableException(String message, Throwable cause) {
        super(message, cause);
    }
}
