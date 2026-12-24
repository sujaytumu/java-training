package complete_system_design.notification_service.messaging;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;
import complete_system_design.notification_service.config.RabbitConfig;

import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicLong;

// Second queue bound with "#": it receives EVERY message from the exchange.
// Shows that one published message can reach several queues, each with its own consumer.
@Component
public class FeedConsumer {
    private static final Logger log = LoggerFactory.getLogger(FeedConsumer.class);
    private final AtomicLong seen = new AtomicLong();

    @RabbitListener(queues = RabbitConfig.FEED_QUEUE)
    public void onMessage(Message message) {
        String key = message.getMessageProperties().getReceivedRoutingKey();
        log.info("FEED #{} routingKey={} body={}", seen.incrementAndGet(), key,
                new String(message.getBody(), StandardCharsets.UTF_8));
    }
}
