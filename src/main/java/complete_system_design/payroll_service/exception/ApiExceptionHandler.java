package complete_system_design.payroll_service.exception;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import java.time.Instant;

// Same error shape as hr-core (timestamp, status, error, message, path).
@RestControllerAdvice
public class ApiExceptionHandler {

    public record ErrorBody(Instant timestamp, int status, String error, String message, String path) {
    }

    @ExceptionHandler(IllegalArgumentException.class)
    ResponseEntity<ErrorBody> badRequest(Exception e, HttpServletRequest r) {
        return error(HttpStatus.BAD_REQUEST, e.getMessage(), r);
    }

    @ExceptionHandler({MethodArgumentTypeMismatchException.class, MissingServletRequestParameterException.class})
    ResponseEntity<ErrorBody> badParameter(Exception e, HttpServletRequest r) {
        return error(HttpStatus.BAD_REQUEST, "Missing or invalid request parameter", r);
    }

    @ExceptionHandler(NotFoundException.class)
    ResponseEntity<ErrorBody> notFound(Exception e, HttpServletRequest r) {
        return error(HttpStatus.NOT_FOUND, e.getMessage(), r);
    }

    @ExceptionHandler(ConflictException.class)
    ResponseEntity<ErrorBody> conflict(Exception e, HttpServletRequest r) {
        return error(HttpStatus.CONFLICT, e.getMessage(), r);
    }

    // hr-core is down or too slow: tell the caller clearly, and fast, instead of hanging.
    @ExceptionHandler(ServiceUnavailableException.class)
    ResponseEntity<ErrorBody> unavailable(Exception e, HttpServletRequest r) {
        return error(HttpStatus.SERVICE_UNAVAILABLE, e.getMessage(), r);
    }

    private ResponseEntity<ErrorBody> error(HttpStatus status, String message, HttpServletRequest r) {
        return ResponseEntity.status(status).body(
                new ErrorBody(Instant.now(), status.value(), status.getReasonPhrase(), message, r.getRequestURI()));
    }
}
