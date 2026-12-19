package week_11.hr_core.exception;

import jakarta.persistence.EntityNotFoundException;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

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
                "Cannot delete or update this record because it is referenced by other records",
                r,
                Map.of()
        );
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
