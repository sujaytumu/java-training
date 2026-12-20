package complete_system_design.hr_core.exception;

import jakarta.persistence.EntityNotFoundException;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

@RestControllerAdvice // Handles exceptions across controllers
public class ApiExceptionHandler {

    // Validation failure from @Valid
    @ExceptionHandler(MethodArgumentNotValidException.class)
    ResponseEntity<?> validation(MethodArgumentNotValidException e,
                                 HttpServletRequest r) {
        Map<String, String> fields = new LinkedHashMap<>();

        e.getBindingResult().getFieldErrors()
                .forEach(x -> fields.put(x.getField(), x.getDefaultMessage()));

        return error(HttpStatus.BAD_REQUEST, "Validation failed", r, fields);
    }

    // Entity not found
    @ExceptionHandler(EntityNotFoundException.class)
    ResponseEntity<?> missing(Exception e, HttpServletRequest r) {
        return error(HttpStatus.NOT_FOUND, e.getMessage(), r, Map.of());
    }

    // Invalid arguments
    @ExceptionHandler(IllegalArgumentException.class)
    ResponseEntity<?> bad(Exception e, HttpServletRequest r) {
        return error(HttpStatus.BAD_REQUEST, e.getMessage(), r, Map.of());
    }

    // Database constraint violation (foreign key, unique constraint, etc.)
    @ExceptionHandler(DataIntegrityViolationException.class)
    ResponseEntity<?> conflict(DataIntegrityViolationException e,
                               HttpServletRequest r) {
        return error(
                HttpStatus.CONFLICT,
                // CSD Phase 1: message that is true for duplicates (unique index) AND for foreign keys.
                // old (week 5): "Cannot delete or update this record because it is referenced by other records"
                "Duplicate value, or this record is referenced by other records",
                r,
                Map.of()
        );
    }

    // CSD Phase 1: two requests changed the same row (@Version mismatch). Week 5 returned 500 here.
    @ExceptionHandler(ObjectOptimisticLockingFailureException.class)
    ResponseEntity<?> stale(Exception e, HttpServletRequest r) {
        return error(HttpStatus.CONFLICT, "Changed by someone else. Reload and retry.", r, Map.of());
    }

    // CSD Phase 1: malformed JSON, wrong enum text, wrong date format in the body.
    @ExceptionHandler(HttpMessageNotReadableException.class)
    ResponseEntity<?> unreadable(Exception e, HttpServletRequest r) {
        return error(HttpStatus.BAD_REQUEST, "Malformed JSON or invalid value in request body", r, Map.of());
    }

    // CSD Phase 1: /employees/abc where a number is expected.
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    ResponseEntity<?> wrongType(MethodArgumentTypeMismatchException e, HttpServletRequest r) {
        return error(HttpStatus.BAD_REQUEST, "Invalid value for parameter '" + e.getName() + "'", r, Map.of());
    }

    // CSD Phase 1: DepartmentService throws ResponseStatusException; give it the same ErrorBody shape.
    @ExceptionHandler(ResponseStatusException.class)
    ResponseEntity<?> status(ResponseStatusException e, HttpServletRequest r) {
        HttpStatus s = HttpStatus.resolve(e.getStatusCode().value());
        if (s == null) s = HttpStatus.INTERNAL_SERVER_ERROR;
        return error(s, e.getReason() == null ? s.getReasonPhrase() : e.getReason(), r, Map.of());
    }

    // CSD Phase 2: too many login attempts.
    @ExceptionHandler(TooManyRequestsException.class)
    ResponseEntity<?> tooMany(Exception e, HttpServletRequest r) {
        return error(HttpStatus.TOO_MANY_REQUESTS, e.getMessage(), r, Map.of());
    }

    // CSD Phase 2: clash with current state (e.g. payroll already running).
    @ExceptionHandler(ConflictException.class)
    ResponseEntity<?> clash(Exception e, HttpServletRequest r) {
        return error(HttpStatus.CONFLICT, e.getMessage(), r, Map.of());
    }

    // Builds common error response
    private ResponseEntity<?> error(HttpStatus s, String m,
                                    HttpServletRequest r,
                                    Map<String, String> f) {
        return ResponseEntity.status(s).body(
                new ErrorBody(
                        Instant.now(),
                        s.value(),
                        s.getReasonPhrase(),
                        m,
                        r.getRequestURI(),
                        f
                )
        );
    }

    // Standard error response structure
    public record ErrorBody(
            Instant timestamp,
            int status,
            String error,
            String message,
            String path,
            Map<String, String> fieldErrors
    ) {
    }
}
