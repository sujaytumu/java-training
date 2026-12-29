package week_5.messaging;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
public class KafkaDomainEventConsumer {
    private static final Logger log = LoggerFactory.getLogger(KafkaDomainEventConsumer.class);

    @KafkaListener(topics = {"employee-events", "leave-events", "payroll-events"},
            groupId = "week5-hr-analytics")
    public void consume(String eventJson) {
        log.info("KAFKA EVENT RECEIVED: {}", eventJson);
    }
}
