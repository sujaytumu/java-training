package complete_system_design.hr_core.messaging;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;
import complete_system_design.hr_core.config.BrokerConfig;

@Component
public class RabbitNotificationConsumer {
    private static final Logger log = LoggerFactory.getLogger(RabbitNotificationConsumer.class);

    @RabbitListener(queues = BrokerConfig.QUEUE)
    public void consume(String notificationJson) {
        log.info("RABBITMQ NOTIFICATION RECEIVED: {}", notificationJson);
    }
}
