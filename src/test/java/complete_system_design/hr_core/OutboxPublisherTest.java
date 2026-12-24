package complete_system_design.hr_core;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;
import org.springframework.test.util.ReflectionTestUtils;
import complete_system_design.hr_core.messaging.OutboxPublisher;
import complete_system_design.hr_core.model.OutboxEvent;
import complete_system_design.hr_core.repo.OutboxRepository;
import complete_system_design.hr_core.service.OutboxService;

import java.util.List;
import java.util.concurrent.CompletableFuture;

import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

// Proves the outbox promise without any broker: a failed send leaves the row alone (it is retried), a good send marks it SENT.
@ExtendWith(MockitoExtension.class)
class OutboxPublisherTest {

    @Mock OutboxRepository repo;
    @Mock OutboxService outbox;
    @Mock KafkaTemplate<String, String> kafka;
    @Mock RabbitTemplate rabbit;
    @InjectMocks OutboxPublisher publisher;

    private OutboxEvent kafkaRow() {
        OutboxEvent e = new OutboxEvent("ev-1", OutboxEvent.Target.KAFKA, "leave-events", "LEAVE:1", "{}");
        ReflectionTestUtils.setField(e, "id", 1L);
        return e;
    }

    @Test
    void brokerDown_recordsFailure_andDoesNotMarkSent() {
        when(repo.findTop50ByStatusOrderByIdAsc(OutboxEvent.Status.PENDING)).thenReturn(List.of(kafkaRow()));
        CompletableFuture<SendResult<String, String>> failed =
                CompletableFuture.failedFuture(new RuntimeException("broker down"));
        when(kafka.send(anyString(), anyString(), anyString())).thenReturn(failed);

        publisher.drain();

        verify(outbox).markFailure(eq(1L), contains("broker down"));
        verify(outbox, never()).markSent(anyLong());
    }

    @Test
    void brokerUp_marksRowSent() {
        when(repo.findTop50ByStatusOrderByIdAsc(OutboxEvent.Status.PENDING)).thenReturn(List.of(kafkaRow()));
        CompletableFuture<SendResult<String, String>> ok = CompletableFuture.completedFuture(null);
        when(kafka.send(anyString(), anyString(), anyString())).thenReturn(ok);

        publisher.drain();

        verify(outbox).markSent(1L);
        verify(outbox, never()).markFailure(anyLong(), anyString());
    }
}
