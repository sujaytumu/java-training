package complete_system_design.hr_core.exception;

// CSD Phase 2: thrown when a client repeats an action too fast (login rate limit). Mapped to HTTP 429.
public class TooManyRequestsException extends RuntimeException {
    public TooManyRequestsException(String message) {
        super(message);
    }
}
