package com.sujay.week6.employee;

import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.loadbalancer.LoadBalanced;
import org.springframework.context.annotation.Bean;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.RestClient;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@SpringBootApplication
public class EmployeeServiceApplication {
    public static void main(String[] args) {
        SpringApplication.run(EmployeeServiceApplication.class, args);
    }

    @Bean
    @LoadBalanced
    RestClient.Builder loadBalancedRestClientBuilder() {
        return RestClient.builder();
    }
}

@RestController
@RequestMapping("/api/v1/employees")
class EmployeeController {
    private final EmployeeService employeeService;
    EmployeeController(EmployeeService employeeService) { this.employeeService = employeeService; }

    @GetMapping
    List<Map<String, Object>> findAll(
            @RequestHeader(value = "X-Correlation-Id", defaultValue = "direct-request") String correlationId) {
        return employeeService.findAll(correlationId);
    }

    @GetMapping("/{id}")
    Map<String, Object> findById(@PathVariable Long id,
            @RequestHeader(value = "X-Correlation-Id", defaultValue = "direct-request") String correlationId) {
        return employeeService.findById(id, correlationId);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    Map<String, Object> create(@RequestBody Map<String, Object> request,
            @RequestHeader(value = "X-Correlation-Id", defaultValue = "direct-request") String correlationId) {
        return employeeService.create(request, correlationId);
    }
}

@org.springframework.stereotype.Service
class EmployeeService {
    private final JdbcTemplate jdbc;
    private final DepartmentLookupService departmentLookup;

    EmployeeService(JdbcTemplate jdbc, DepartmentLookupService departmentLookup) {
        this.jdbc = jdbc;
        this.departmentLookup = departmentLookup;
    }

    List<Map<String, Object>> findAll(String correlationId) {
        return jdbc.queryForList("select id,employee_code,full_name,email,department_id,salary,version from employees order by id")
                .stream().map(row -> enrich(row, correlationId)).toList();
    }

    Map<String, Object> findById(Long id, String correlationId) {
        List<Map<String, Object>> rows = jdbc.queryForList(
                "select id,employee_code,full_name,email,department_id,salary,version from employees where id=?", id);
        if (rows.isEmpty()) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Employee not found: " + id);
        return enrich(rows.get(0), correlationId);
    }

    @Transactional
    Map<String, Object> create(Map<String, Object> request, String correlationId) {
        String code = requiredText(request, "employeeCode");
        String name = requiredText(request, "fullName");
        String email = requiredText(request, "email");
        if (!email.matches("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$")) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "email must be valid");
        }
        Long departmentId = requiredLong(request, "departmentId");
        BigDecimal salary = requiredMoney(request, "salary");

        Map<String, Object> department = departmentLookup.findDepartment(departmentId, correlationId);
        if (!"UP".equals(department.get("status"))) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "Cannot create employee while Department Service is unavailable");
        }

        jdbc.update("insert into employees(employee_code,full_name,email,department_id,salary,version) values(?,?,?,?,?,0)",
                code, name, email, departmentId, salary);
        Long id = jdbc.queryForObject("select id from employees where employee_code=?", Long.class, code);
        return findById(id, correlationId);
    }

    private Map<String, Object> enrich(Map<String, Object> row, String correlationId) {
        Long departmentId = ((Number) row.get("DEPARTMENT_ID")).longValue();
        Map<String, Object> department = departmentLookup.findDepartment(departmentId, correlationId);
        return Map.of(
                "id", row.get("ID"),
                "employeeCode", row.get("EMPLOYEE_CODE"),
                "fullName", row.get("FULL_NAME"),
                "email", row.get("EMAIL"),
                "departmentId", departmentId,
                "salary", row.get("SALARY"),
                "version", row.get("VERSION"),
                "department", department,
                "correlationId", correlationId
        );
    }

    private String requiredText(Map<String, Object> body, String key) {
        Object value = body.get(key);
        if (!(value instanceof String text) || text.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, key + " is required");
        }
        return text.trim();
    }

    private Long requiredLong(Map<String, Object> body, String key) {
        Object value = body.get(key);
        if (!(value instanceof Number number) || number.longValue() <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, key + " must be a positive number");
        }
        return number.longValue();
    }

    private BigDecimal requiredMoney(Map<String, Object> body, String key) {
        try {
            BigDecimal value = new BigDecimal(String.valueOf(body.get(key)));
            if (value.signum() <= 0) throw new NumberFormatException();
            return value;
        } catch (NumberFormatException ex) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, key + " must be a positive amount");
        }
    }
}

@org.springframework.stereotype.Service
class DepartmentLookupService {
    private final RestClient client;

    DepartmentLookupService(@LoadBalanced RestClient.Builder builder) {
        this.client = builder.build();
    }

    @CircuitBreaker(name = "departmentLookup", fallbackMethod = "departmentFallback")
    Map<String, Object> findDepartment(Long id, String correlationId) {
        return client.get()
                .uri("http://department-service/api/v1/departments/{id}", id)
                .header("X-Correlation-Id", correlationId)
                .retrieve()
                .body(new ParameterizedTypeReference<>() {});
    }

    private Map<String, Object> departmentFallback(Long id, String correlationId, Throwable cause) {
        return Map.of(
                "id", id,
                "code", "UNKNOWN",
                "name", "Department service temporarily unavailable",
                "costCenter", "UNKNOWN",
                "instanceId", "CIRCUIT-BREAKER-FALLBACK",
                "correlationId", correlationId,
                "status", "DEGRADED",
                "cause", cause.getClass().getSimpleName()
        );
    }
}
