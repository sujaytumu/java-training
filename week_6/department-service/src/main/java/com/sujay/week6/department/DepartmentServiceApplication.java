package com.sujay.week6.department;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;

@SpringBootApplication
public class DepartmentServiceApplication {
    public static void main(String[] args) {
        SpringApplication.run(DepartmentServiceApplication.class, args);
    }

    @Bean
    CommandLineRunner seedDepartments(JdbcTemplate jdbc) {
        return args -> {
            if (jdbc.queryForObject("select count(*) from departments", Long.class) == 0) {
                jdbc.update("insert into departments(code,name,cost_center) values (?,?,?)", "ENG", "Engineering", "CC-100");
                jdbc.update("insert into departments(code,name,cost_center) values (?,?,?)", "HR", "Human Resources", "CC-200");
                jdbc.update("insert into departments(code,name,cost_center) values (?,?,?)", "FIN", "Finance", "CC-300");
                jdbc.update("insert into departments(code,name,cost_center) values (?,?,?)", "OPS", "Operations", "CC-400");
            }
        };
    }
}

@RestController
@RequestMapping("/api/v1/departments")
class DepartmentController {
    private final JdbcTemplate jdbc;
    private final FailureSwitch failureSwitch;
    private final String instanceId;

    DepartmentController(JdbcTemplate jdbc, FailureSwitch failureSwitch,
                         @Value("${eureka.instance.instance-id}") String instanceId) {
        this.jdbc = jdbc;
        this.failureSwitch = failureSwitch;
        this.instanceId = instanceId;
    }

    @GetMapping
    List<Map<String, Object>> findAll(@RequestHeader(value = "X-Correlation-Id", required = false) String correlationId) {
        failIfEnabled();
        return jdbc.queryForList("select id,code,name,cost_center from departments order by id")
                .stream().map(row -> enrich(row, correlationId)).toList();
    }

    @GetMapping("/{id}")
    Map<String, Object> findById(@PathVariable Long id,
            @RequestHeader(value = "X-Correlation-Id", required = false) String correlationId) {
        failIfEnabled();
        List<Map<String, Object>> rows = jdbc.queryForList(
                "select id,code,name,cost_center from departments where id=?", id);
        if (rows.isEmpty()) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Department not found: " + id);
        return enrich(rows.get(0), correlationId);
    }

    private Map<String, Object> enrich(Map<String, Object> row, String correlationId) {
        return Map.of("id", row.get("ID"), "code", row.get("CODE"), "name", row.get("NAME"),
                "costCenter", row.get("COST_CENTER"), "instanceId", instanceId,
                "correlationId", correlationId == null ? "not-provided" : correlationId, "status", "UP");
    }

    private void failIfEnabled() {
        if (failureSwitch.enabled.get()) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "DEMO FAILURE: department dependency is temporarily unavailable");
        }
    }
}

@RestController
@RequestMapping("/api/v1/demo")
class DepartmentFailureController {
    private final FailureSwitch failureSwitch;
    DepartmentFailureController(FailureSwitch failureSwitch) { this.failureSwitch = failureSwitch; }

    @PostMapping("/failure")
    Map<String, Object> toggle(@RequestParam boolean enabled) {
        failureSwitch.enabled.set(enabled);
        return Map.of("demoFailureEnabled", enabled,
                "message", enabled ? "Department reads now return HTTP 503" : "Department reads restored");
    }
}

@org.springframework.stereotype.Component
class FailureSwitch {
    final AtomicBoolean enabled = new AtomicBoolean(false);
}
