package complete_system_design.payroll_service;

import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import complete_system_design.payroll_service.client.HrCoreClient;
import complete_system_design.payroll_service.client.PayrollInput;
import complete_system_design.payroll_service.exception.NotFoundException;
import complete_system_design.payroll_service.exception.ServiceUnavailableException;

import java.io.IOException;
import java.math.BigDecimal;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.nio.charset.StandardCharsets;
import java.time.YearMonth;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

// A tiny fake hr-core (JDK HttpServer) proves: happy path, key header sent, 404 mapping, and "hr-core is down" -> 503.
class HrCoreClientTest {

    private HttpServer server;

    @AfterEach
    void stop() {
        if (server != null) {
            server.stop(0);
        }
    }

    private HttpServer start(int status, String body, AtomicReference<String> keySeen) throws IOException {
        server = HttpServer.create(new InetSocketAddress("localhost", 0), 0);
        server.createContext("/internal/v1/employees/1/payroll-input", ex -> {
            keySeen.set(ex.getRequestHeaders().getFirst("X-Internal-Key"));
            byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
            ex.getResponseHeaders().add("Content-Type", "application/json");
            ex.sendResponseHeaders(status, bytes.length);
            ex.getResponseBody().write(bytes);
            ex.close();
        });
        server.start();
        return server;
    }

    private HrCoreClient clientFor(int port) {
        return new HrCoreClient("http://localhost:" + port, "secret-key", 500, 500);
    }

    @Test
    void happyPath_returnsInput_andSendsInternalKey() throws IOException {
        AtomicReference<String> key = new AtomicReference<>();
        start(200, "{\"employeeId\":1,\"employeeName\":\"Asha\",\"salary\":60000.00,\"unpaidLeaveDays\":3,\"extra\":\"ignored\"}", key);

        PayrollInput in = clientFor(server.getAddress().getPort()).payrollInput(1L, YearMonth.of(2026, 12));

        assertEquals("Asha", in.employeeName());
        assertEquals(0, new BigDecimal("60000").compareTo(in.salary()));
        assertEquals(3, in.unpaidLeaveDays());
        assertEquals("secret-key", key.get());
    }

    @Test
    void unknownEmployee_becomesNotFound() throws IOException {
        start(404, "{}", new AtomicReference<>());
        HrCoreClient client = clientFor(server.getAddress().getPort());
        assertThrows(NotFoundException.class, () -> client.payrollInput(1L, YearMonth.of(2026, 12)));
    }

    @Test
    void hrCoreDown_becomesServiceUnavailable() throws IOException {
        int closedPort;
        try (ServerSocket s = new ServerSocket(0)) {
            closedPort = s.getLocalPort();
        } // closed again: nothing listens on this port
        HrCoreClient client = clientFor(closedPort);
        assertThrows(ServiceUnavailableException.class, () -> client.payrollInput(1L, YearMonth.of(2026, 12)));
    }
}
