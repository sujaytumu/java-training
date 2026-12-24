package complete_system_design.payroll_service.messaging;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import complete_system_design.payroll_service.model.OutboxEvent;
import complete_system_design.payroll_service.repo.OutboxRepository;
import complete_system_design.payroll_service.service.OutboxService;

import java.util.List;
import java.util.concurrent.TimeUnit;

// Every second, send PENDING outbox rows to Kafka / RabbitMQ and mark them SENT.
// Delivery is AT-LEAST-ONCE: if the app dies after the broker accepted a message but before markSent,
// the row is sent again after restart. That is why consumers must be idempotent (Phases 4 and 5).
@Component
public class OutboxPublisher {
    private static final Logger log = LoggerFactory.getLogger(OutboxPublisher.class);

    private final OutboxRepository repo;
    private final OutboxService outbox;
    private final KafkaTemplate<String, String> kafka;
    private final RabbitTemplate rabbit;

    public OutboxPublisher(OutboxRepository repo, OutboxService outbox,
                           KafkaTemplate<String, String> kafka, RabbitTemplate rabbit) {
        this.repo = repo;
        this.outbox = outbox;
        this.kafka = kafka;
        this.rabbit = rabbit;
    }

    @Scheduled(fixedDelayString = "${app.outbox.poll-ms:1000}")
    public void drain() {
        List<OutboxEvent> batch = repo.findTop50ByStatusOrderByIdAsc(OutboxEvent.Status.PENDING);
        for (OutboxEvent e : batch) {
            try {
                send(e);
                outbox.markSent(e.getId());
                log.info("Outbox sent id={} type={} target={} destination={}",
                        e.getId(), e.getEventId(), e.getTarget(), e.getDestination());
            } catch (Exception ex) {
                outbox.markFailure(e.getId(), ex.getClass().getSimpleName() + ": " + ex.getMessage());
                log.warn("Outbox send failed id={} target={} attempt will be retried: {}",
                        e.getId(), e.getTarget(), ex.getMessage());
                // Stop this round: a broker that is down would make every other row wait for its own timeout.
                // Order is kept, and the row is parked as FAILED after app.outbox.max-attempts tries.
                break;
            }
        }
    }

    private void send(OutboxEvent e) throws Exception {
        if (e.getTarget() == OutboxEvent.Target.KAFKA) {
            // .get(...) waits for the broker's acknowledgement; no ack = exception = row stays PENDING.
            kafka.send(e.getDestination(), e.getRoutingKey(), e.getPayload()).get(5, TimeUnit.SECONDS);
        } else {
            // Publisher confirm: invoke() keeps ONE channel for both calls, and waitForConfirmsOrDie
            // blocks until RabbitMQ says it accepted the message (or throws after 5 seconds).
            rabbit.invoke(ops -> {
                ops.convertAndSend(e.getDestination(), e.getRoutingKey(), e.getPayload());
                ops.waitForConfirmsOrDie(5000);
                return true;
            });
        }
    }
}
