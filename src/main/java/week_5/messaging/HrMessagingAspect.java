package week_5.messaging;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.apache.kafka.clients.producer.RecordMetadata;
import org.aspectj.lang.annotation.AfterReturning;
import org.aspectj.lang.annotation.Aspect;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;
import week_4.dto.ApiDtos.EmployeeResponse;
import week_4.dto.LeaveDtos.LeaveResponse;
import week_4.dto.PayrollDtos.PayrollResponse;
import week_5.config.Week5BrokerConfiguration;

import java.time.Instant;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

@Aspect
@Component
@Order(Ordered.LOWEST_PRECEDENCE)
public class HrMessagingAspect {

    private final MessagingEventPublisher events;

    public HrMessagingAspect(MessagingEventPublisher events) {
        this.events = events;
    }

    @AfterReturning(pointcut = "execution(* week_4.service.EmployeeService.create(..))", returning = "result")
    public void employeeCreated(EmployeeResponse result) {
        events.domain("EMPLOYEE_CREATED", "EMPLOYEE", result.id(),
                "Employee " + result.name() + " created");
    }

    @AfterReturning(pointcut = "execution(* week_4.service.EmployeeService.replace(..))", returning = "result")
    public void employeeUpdated(EmployeeResponse result) {
        events.domain("EMPLOYEE_UPDATED", "EMPLOYEE", result.id(),
                "Employee " + result.name() + " updated");
    }

    @AfterReturning(pointcut = "execution(* week_4.service.EmployeeService.delete(..)) && args(id)")
    public void employeeDeleted(Long id) {
        events.domain("EMPLOYEE_DELETED", "EMPLOYEE", id, "Employee " + id + " deleted");
    }

    @AfterReturning(pointcut = "execution(* week_4.service.LeaveService.apply(..))", returning = "result")
    public void leaveApplied(LeaveResponse result) {
        String message = "Leave request " + result.id() + " submitted for employee " + result.employeeId();
        events.domain("LEAVE_APPLIED", "LEAVE", result.id(), message);
        events.notification("LEAVE_APPLIED", message);
    }

    @AfterReturning(pointcut = "execution(* week_4.service.LeaveService.decide(..))", returning = "result")
    public void leaveDecided(LeaveResponse result) {
        String type = "LEAVE_" + result.status();
        String message = "Leave request " + result.id() + " was " + result.status();
        events.domain(type, "LEAVE", result.id(), message);
        events.notification(type, message);
    }

    @AfterReturning(pointcut = "execution(* week_4.service.PayrollService.generate(..))", returning = "result")
    public void payrollGenerated(PayrollResponse result) {
        String message = "Payroll generated for employee " + result.employeeId() + " for " + result.yearMonth();
        events.domain("PAYROLL_GENERATED", "PAYROLL", result.id(), message);
        events.notification("PAYROLL_GENERATED", message);
    }
}

/** Shared JSON event envelope used by both brokers. */
record MessagingEvent(String eventId, String eventType, String aggregateType,
                      Long aggregateId, String message, Instant occurredAt) {
    static MessagingEvent create(String type, String aggregate, Long id, String message) {
        return new MessagingEvent(UUID.randomUUID().toString(), type, aggregate, id, message, Instant.now());
    }
}

record BrokerDispatchEvent(MessagingEvent message, boolean rabbit, boolean kafka) {
}

/** Service-facing publisher: events are held inside Spring until the transaction commits. */
@Component
class MessagingEventPublisher {
    private final ApplicationEventPublisher publisher;

    MessagingEventPublisher(ApplicationEventPublisher publisher) {
        this.publisher = publisher;
    }

    void notification(String type, String message) {
        publisher.publishEvent(new BrokerDispatchEvent(
                MessagingEvent.create(type, "NOTIFICATION", null, message), true, false));
    }

    void domain(String type, String aggregate, Long id, String message) {
        publisher.publishEvent(new BrokerDispatchEvent(
                MessagingEvent.create(type, aggregate, id, message), false, true));
    }
}

/** Sends events only after their database transaction commits. */
@Component
class BrokerEventDispatcher {
    private static final Logger log = LoggerFactory.getLogger(BrokerEventDispatcher.class);
    private final RabbitTemplate rabbit;
    private final KafkaTemplate<String, String> kafka;
    private final ObjectMapper mapper;

    @Value("${app.messaging.kafka.employee-topic:employee-events}")
    private String employeeTopic;
    @Value("${app.messaging.kafka.leave-topic:leave-events}")
    private String leaveTopic;
    @Value("${app.messaging.kafka.payroll-topic:payroll-events}")
    private String payrollTopic;

    BrokerEventDispatcher(RabbitTemplate rabbit, KafkaTemplate<String, String> kafka, ObjectMapper mapper) {
        this.rabbit = rabbit;
        this.kafka = kafka;
        this.mapper = mapper;
    }

    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void dispatch(BrokerDispatchEvent dispatch) {
        MessagingEvent event = dispatch.message();
        final String json;
        try {
            json = mapper.writeValueAsString(event);
        } catch (JsonProcessingException ex) {
            log.error("Cannot serialize event {}", event.eventId(), ex);
            return;
        }

        if (dispatch.rabbit()) {
            try {
                rabbit.convertAndSend(Week5BrokerConfiguration.EXCHANGE,
                        Week5BrokerConfiguration.ROUTING_KEY, json);
                log.info("Published notification {} to RabbitMQ", event.eventId());
            } catch (RuntimeException ex) {
                log.error("RabbitMQ publish failed for event {}", event.eventId(), ex);
            }
        }

        if (dispatch.kafka()) {
            String topic = switch (event.aggregateType()) {
                case "EMPLOYEE" -> employeeTopic;
                case "LEAVE" -> leaveTopic;
                case "PAYROLL" -> payrollTopic;
                default -> throw new IllegalArgumentException("Unsupported aggregate " + event.aggregateType());
            };
            String key = event.aggregateType() + ":" + event.aggregateId();
            kafka.send(topic, key, json).whenComplete((result, error) -> {
                if (error != null) {
                    log.error("Kafka publish failed for event {}", event.eventId(), error);
                } else {
                    RecordMetadata metadata = result.getRecordMetadata();
                    log.info("Published {} to Kafka topic {} partition {} offset {}",
                            event.eventType(), topic, metadata.partition(), metadata.offset());
                }
            });
        }
    }
}

/** Demo consumer: notification work is received independently of the HTTP request. */
@Component
class RabbitNotificationConsumer {
    private static final Logger log = LoggerFactory.getLogger(RabbitNotificationConsumer.class);

    @RabbitListener(queues = Week5BrokerConfiguration.QUEUE)
    public void receive(String json) {
        log.info("RABBITMQ NOTIFICATION CONSUMED: {}", json);
    }
}

/** Independent Kafka consumer group for the HR domain-event stream. */
@Component
class KafkaDomainEventConsumer {
    private static final Logger log = LoggerFactory.getLogger(KafkaDomainEventConsumer.class);

    @KafkaListener(topics = {"employee-events", "leave-events", "payroll-events"},
            groupId = "week5-hr-analytics")
    public void receive(String json) {
        log.info("KAFKA DOMAIN EVENT CONSUMED: {}", json);
    }
}
