package complete_system_design.hr_core.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
public class NotificationService {
    private static final Logger log = LoggerFactory.getLogger(NotificationService.class);

    // Keeps the original Week 4-style application log; RabbitMQ delivery is explicit
    // in LeaveService and PayrollService through MessagingService.
    public void send(String event, String message) {
        log.info("NOTIFICATION [{}] {}", event, message);
    }
}
