package complete_system_design.payroll_service.client;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;
import complete_system_design.payroll_service.exception.NotFoundException;
import complete_system_design.payroll_service.exception.ServiceUnavailableException;

import java.time.YearMonth;

// The synchronous call from payroll-service to hr-core.
// Rules for any call to another service:
//   1. TIMEOUTS: never wait forever (connect 1 s, read 2 s).
//   2. RETRY only calls that are safe to repeat (this is a GET), and only a little (2 attempts).
//   3. Turn failures into ONE clear exception (503) instead of leaking low-level errors.
// A circuit breaker (stop calling a dead service for a while) is a stretch task.
@Component
public class HrCoreClient {
    private static final Logger log = LoggerFactory.getLogger(HrCoreClient.class);
    private static final int ATTEMPTS = 2;

    private final RestClient http;

    public HrCoreClient(@Value("${app.hr-core.base-url}") String baseUrl,
                        @Value("${app.hr-core.internal-key}") String internalKey,
                        @Value("${app.hr-core.connect-timeout-ms:1000}") int connectTimeoutMs,
                        @Value("${app.hr-core.read-timeout-ms:2000}") int readTimeoutMs) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(connectTimeoutMs);
        factory.setReadTimeout(readTimeoutMs);
        this.http = RestClient.builder()
                .baseUrl(baseUrl)
                .requestFactory(factory)
                .defaultHeader("X-Internal-Key", internalKey)
                .build();
    }

    public PayrollInput payrollInput(Long employeeId, YearMonth period) {
        ResourceAccessException last = null;
        for (int attempt = 1; attempt <= ATTEMPTS; attempt++) {
            try {
                // Pass the correlation id on, so one user action can be followed across both services' logs.
                String cid = MDC.get("cid");
                return http.get()
                        .uri("/internal/v1/employees/{id}/payroll-input?year={y}&month={m}",
                                employeeId, period.getYear(), period.getMonthValue())
                        .headers(h -> {
                            if (cid != null) {
                                h.set("X-Correlation-Id", cid);
                            }
                        })
                        .retrieve()
                        .body(PayrollInput.class);
            } catch (HttpClientErrorException.NotFound e) {
                // hr-core answered: this employee does not exist. Retrying cannot help.
                throw new NotFoundException("Employee not found: " + employeeId);
            } catch (RestClientResponseException e) {
                // hr-core answered with another error status (401 wrong key, 500 ...). Not a timeout, do not retry.
                throw new ServiceUnavailableException("hr-core returned HTTP " + e.getStatusCode().value(), e);
            } catch (ResourceAccessException e) {
                // I/O problem: connection refused, connect timeout, read timeout.
                last = e;
                log.warn("hr-core call failed (attempt {}/{}): {}", attempt, ATTEMPTS, e.getMessage());
            }
        }
        throw new ServiceUnavailableException("hr-core is unavailable, try again later", last);
    }
}
