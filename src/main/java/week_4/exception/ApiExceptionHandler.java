//package week_4.exception;
//
//import jakarta.persistence.EntityNotFoundException;
//import jakarta.servlet.http.HttpServletRequest;
//import org.springframework.dao.DataIntegrityViolationException;
//import org.springframework.http.HttpStatus;
//import org.springframework.http.ResponseEntity;
//import org.springframework.web.bind.MethodArgumentNotValidException;
//import org.springframework.web.bind.annotation.ExceptionHandler;
//import org.springframework.web.bind.annotation.RestControllerAdvice;
//
//import java.time.Instant;
//import java.util.LinkedHashMap;
//import java.util.Map;
//
//@RestControllerAdvice // Handles exceptions across controllers
//public class ApiExceptionHandler {
//
//    // Validation failure from @Valid
//    @ExceptionHandler(MethodArgumentNotValidException.class)
//    ResponseEntity<?> validation(MethodArgumentNotValidException e,
//                                 HttpServletRequest r) {
//        Map<String, String> fields = new LinkedHashMap<>();
//
//        e.getBindingResult().getFieldErrors()
//                .forEach(x -> fields.put(x.getField(), x.getDefaultMessage()));
//
//        return error(HttpStatus.BAD_REQUEST, "Validation failed", r, fields);
//    }
//
//    // Entity not found
//    @ExceptionHandler(EntityNotFoundException.class)
//    ResponseEntity<?> missing(Exception e, HttpServletRequest r) {
//        return error(HttpStatus.NOT_FOUND, e.getMessage(), r, Map.of());
//    }
//
//    // Invalid arguments
//    @ExceptionHandler(IllegalArgumentException.class)
//    ResponseEntity<?> bad(Exception e, HttpServletRequest r) {
//        return error(HttpStatus.BAD_REQUEST, e.getMessage(), r, Map.of());
//    }
//
//    // Database constraint violation (foreign key, unique constraint, etc.)
//    @ExceptionHandler(DataIntegrityViolationException.class)
//    ResponseEntity<?> conflict(DataIntegrityViolationException e,
//                               HttpServletRequest r) {
//        return error(
//                HttpStatus.CONFLICT,
//                "Cannot delete or update this record because it is referenced by other records",
//                r,
//                Map.of()
//        );
//    }
//
//    // Builds common error response
//    private ResponseEntity<?> error(HttpStatus s, String m,
//                                    HttpServletRequest r,
//                                    Map<String, String> f) {
//        return ResponseEntity.status(s).body(
//                new ErrorBody(
//                        Instant.now(),
//                        s.value(),
//                        s.getReasonPhrase(),
//                        m,
//                        r.getRequestURI(),
//                        f
//                )
//        );
//    }
//
//    // Standard error response structure
//    public record ErrorBody(
//            Instant timestamp,
//            int status,
//            String error,
//            String message,
//            String path,
//            Map<String, String> fieldErrors
//    ) {
//    }
//}



package week_4.exception;

import jakarta.persistence.EntityNotFoundException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolationException;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;

import org.springframework.data.redis.RedisConnectionFailureException;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import org.springframework.http.converter.HttpMessageNotReadableException;

import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;

import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
//ser/deser excepn
import org.springframework.data.redis.serializer.SerializationException;

@RestControllerAdvice
public class ApiExceptionHandler {

    private static final Logger log =
            LoggerFactory.getLogger(ApiExceptionHandler.class);

    // 1. DTO validation failure from @Valid
    @ExceptionHandler(MethodArgumentNotValidException.class)
    ResponseEntity<?> validation(
            MethodArgumentNotValidException e,
            HttpServletRequest r) {

        Map<String, String> fields = new LinkedHashMap<>();

        e.getBindingResult().getFieldErrors()
                .forEach(x -> fields.put(
                        x.getField(),
                        x.getDefaultMessage()
                ));

        return error(
                HttpStatus.BAD_REQUEST,
                "Validation failed",
                r,
                fields
        );
    }

    // 2. Method-level validation failure
    @ExceptionHandler(ConstraintViolationException.class)
    ResponseEntity<?> constraintViolation(
            ConstraintViolationException e,
            HttpServletRequest r) {

        return error(
                HttpStatus.BAD_REQUEST,
                "Constraint validation failed",
                r,
                Map.of()
        );
    }

    // 3. Invalid JSON, date format or enum value
    @ExceptionHandler(HttpMessageNotReadableException.class)
    ResponseEntity<?> invalidJson(
            HttpMessageNotReadableException e,
            HttpServletRequest r) {

        return error(
                HttpStatus.BAD_REQUEST,
                "Invalid request body or JSON format",
                r,
                Map.of()
        );
    }

    // 4. Invalid path variable or request parameter type
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    ResponseEntity<?> typeMismatch(
            MethodArgumentTypeMismatchException e,
            HttpServletRequest r) {

        return error(
                HttpStatus.BAD_REQUEST,
                "Invalid value for parameter: " + e.getName(),
                r,
                Map.of()
        );
    }

    // 5. Missing required request parameter
    @ExceptionHandler(MissingServletRequestParameterException.class)
    ResponseEntity<?> missingParameter(
            MissingServletRequestParameterException e,
            HttpServletRequest r) {

        return error(
                HttpStatus.BAD_REQUEST,
                "Required parameter missing: " + e.getParameterName(),
                r,
                Map.of()
        );
    }

    // 6. Entity not found
    @ExceptionHandler(EntityNotFoundException.class)
    ResponseEntity<?> missing(
            EntityNotFoundException e,
            HttpServletRequest r) {

        return error(
                HttpStatus.NOT_FOUND,
                e.getMessage(),
                r,
                Map.of()
        );
    }

    // 7. Service-defined HTTP status
    @ExceptionHandler(ResponseStatusException.class)
    ResponseEntity<?> responseStatus(
            ResponseStatusException e,
            HttpServletRequest r) {

        HttpStatus status = HttpStatus.valueOf(
                e.getStatusCode().value()
        );

        return error(
                status,
                e.getReason() != null
                        ? e.getReason()
                        : status.getReasonPhrase(),
                r,
                Map.of()
        );
    }

    // 8. Invalid business arguments
    @ExceptionHandler(IllegalArgumentException.class)
    ResponseEntity<?> bad(
            IllegalArgumentException e,
            HttpServletRequest r) {

        return error(
                HttpStatus.BAD_REQUEST,
                e.getMessage(),
                r,
                Map.of()
        );
    }

    // 9. Duplicate records, foreign keys and database constraints
    @ExceptionHandler(DataIntegrityViolationException.class)
    ResponseEntity<?> conflict(
            DataIntegrityViolationException e,
            HttpServletRequest r) {

        return error(
                HttpStatus.CONFLICT,
                "The operation conflicts with existing database records",
                r,
                Map.of()
        );
    }

    // 10. Concurrent update conflict
    @ExceptionHandler(OptimisticLockingFailureException.class)
    ResponseEntity<?> optimisticLock(
            OptimisticLockingFailureException e,
            HttpServletRequest r) {

        return error(
                HttpStatus.CONFLICT,
                "The record was modified by another transaction. Please refresh and retry.",
                r,
                Map.of()
        );
    }

    // 11. Unsupported HTTP method
    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    ResponseEntity<?> methodNotAllowed(
            HttpRequestMethodNotSupportedException e,
            HttpServletRequest r) {

        return error(
                HttpStatus.METHOD_NOT_ALLOWED,
                "HTTP method not supported for this endpoint",
                r,
                Map.of()
        );
    }

    // 12. Unsupported request content type
    @ExceptionHandler(HttpMediaTypeNotSupportedException.class)
    ResponseEntity<?> unsupportedMediaType(
            HttpMediaTypeNotSupportedException e,
            HttpServletRequest r) {

        return error(
                HttpStatus.UNSUPPORTED_MEDIA_TYPE,
                "Unsupported Content-Type",
                r,
                Map.of()
        );
    }

    // 13. Redis unavailable
    @ExceptionHandler(RedisConnectionFailureException.class)
    ResponseEntity<?> redisUnavailable(
            RedisConnectionFailureException e,
            HttpServletRequest r) {

        log.error("Redis connection failed", e);

        return error(
                HttpStatus.SERVICE_UNAVAILABLE,
                "Redis service is currently unavailable",
                r,
                Map.of()
        );
    }


    // 14. Redis serialization/deserialization failure
    @ExceptionHandler(SerializationException.class)
    ResponseEntity<?> redisSerialization(
            SerializationException e,
            HttpServletRequest r) {

        log.error("Redis serialization/deserialization failed", e);

        return error(
                HttpStatus.INTERNAL_SERVER_ERROR,
                "Redis cache data could not be serialized or deserialized",
                r,
                Map.of()
        );
    }

    // 15. Database connection/resource unavailable
    @ExceptionHandler(DataAccessResourceFailureException.class)
    ResponseEntity<?> databaseUnavailable(
            DataAccessResourceFailureException e,
            HttpServletRequest r) {

        log.error("Database resource unavailable", e);

        return error(
                HttpStatus.SERVICE_UNAVAILABLE,
                "Database service is currently unavailable",
                r,
                Map.of()
        );
    }

    // 16. Any genuinely unexpected application exception
    @ExceptionHandler(Exception.class)
    ResponseEntity<?> internalError(
            Exception e,
            HttpServletRequest r) {

        log.error(
                "Unexpected error while processing request: {} {}",
                r.getMethod(),
                r.getRequestURI(),
                e
        );

        return error(
                HttpStatus.INTERNAL_SERVER_ERROR,
                "An unexpected server error occurred",
                r,
                Map.of()
        );
    }

    // Common error response builder
    private ResponseEntity<?> error(
            HttpStatus s,
            String m,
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

    // Standard API error structure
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
