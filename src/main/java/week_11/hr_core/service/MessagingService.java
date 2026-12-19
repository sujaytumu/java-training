package week_11.hr_core.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import week_11.hr_core.config.BrokerConfig;

import java.time.Instant;
import java.util.UUID;

@Service
public class MessagingService {
    private static final Logger log = LoggerFactory.getLogger(MessagingService.class);

    private final RabbitTemplate rabbitTemplate;
    private final KafkaTemplate<String, String> kafkaTemplate;
    private final ObjectMapper objectMapper;

    public MessagingService(RabbitTemplate rabbitTemplate,
                            KafkaTemplate<String, String> kafkaTemplate,
                            ObjectMapper objectMapper) {
        this.rabbitTemplate = rabbitTemplate;
        this.kafkaTemplate = kafkaTemplate;
        this.objectMapper = objectMapper;
    }

    public void publishKafka(String topic, String key, String eventType,
                             String aggregateType, Long aggregateId, String message) {
        String payload = toJson(new HrEvent(UUID.randomUUID().toString(), eventType,
                aggregateType, aggregateId, message, Instant.now()));
        afterCommit(() -> {
            try {
                kafkaTemplate.send(topic, key, payload)
                        .whenComplete((result, error) -> {
                            if (error != null) {
                                log.error("Kafka publish failed: {}", eventType, error);
                            } else {
                                log.info("Kafka published {} to {} partition {} offset {}",
                                        eventType, topic,
                                        result.getRecordMetadata().partition(),
                                        result.getRecordMetadata().offset());
                            }
                        });
            } catch (RuntimeException ex) {
                log.error("Kafka send could not be started for event {}", eventType, ex);
            }
        });
    }

    public void sendRabbitNotification(String eventType, String message) {
        String payload = toJson(new HrEvent(UUID.randomUUID().toString(), eventType,
                "NOTIFICATION", null, message, Instant.now()));
        afterCommit(() -> {
            try {
                rabbitTemplate.convertAndSend(BrokerConfig.EXCHANGE,
                        BrokerConfig.ROUTING_KEY, payload);
                log.info("RabbitMQ notification published: {}", eventType);
            } catch (RuntimeException ex) {
                log.error("RabbitMQ publish failed: {}", eventType, ex);
            }
        });
    }

    private String toJson(HrEvent event) {
        try {
            return objectMapper.writeValueAsString(event);
        } catch (JsonProcessingException ex) {
            throw new IllegalStateException("Could not serialize messaging event", ex);
        }
    }

    // The service is called inside @Transactional methods. Publish only after MySQL commits.
    private void afterCommit(Runnable action) {
        if (TransactionSynchronizationManager.isSynchronizationActive()
                && TransactionSynchronizationManager.isActualTransactionActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    action.run();
                }
            });
        } else {
            action.run();
        }
    }

    public record HrEvent(String eventId, String eventType, String aggregateType,
                          Long aggregateId, String message, Instant occurredAt) {
    }
}
