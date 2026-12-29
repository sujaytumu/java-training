package week_5.messaging;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;
import week_5.config.BrokerConfig;

@Component
public class RabbitNotificationConsumer {
    private static final Logger log = LoggerFactory.getLogger(RabbitNotificationConsumer.class);

    @RabbitListener(queues = BrokerConfig.QUEUE)
    public void consume(String notificationJson) {
        log.info("RABBITMQ NOTIFICATION RECEIVED: {}", notificationJson);
    }
}
