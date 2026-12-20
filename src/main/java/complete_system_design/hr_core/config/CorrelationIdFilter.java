package complete_system_design.hr_core.config;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.MDC;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.UUID;

// CSD Phase 1: gives every request a correlation id so one user action can be followed in the logs
// (and later across services and events).
// Runs BEFORE the Spring Security chain (highest precedence), so even rejected requests get an id.
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class CorrelationIdFilter extends OncePerRequestFilter {
    public static final String HEADER = "X-Correlation-Id";
    public static final String MDC_KEY = "cid";

    @Override
    protected void doFilterInternal(HttpServletRequest req, HttpServletResponse res, FilterChain chain)
            throws ServletException, IOException {
        String cid = req.getHeader(HEADER);
        // Accept a caller's id only if it is short and made of safe characters (prevents log injection).
        if (cid == null || !cid.matches("[A-Za-z0-9._-]{1,64}")) {
            cid = UUID.randomUUID().toString();
        }
        // MDC = a per-thread map the log pattern can read: %X{cid}
        MDC.put(MDC_KEY, cid);
        res.setHeader(HEADER, cid);
        try {
            chain.doFilter(req, res);
        } finally {
            MDC.remove(MDC_KEY); // threads are reused, so always clean up
        }
    }
}
