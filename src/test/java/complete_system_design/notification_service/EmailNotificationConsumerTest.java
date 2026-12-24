package complete_system_design.notification_service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageBuilder;
import complete_system_design.notification_service.messaging.EmailNotificationConsumer;
import complete_system_design.notification_service.model.NotificationLog;
import complete_system_design.notification_service.repo.NotificationLogRepository;

import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

// Idempotent consumer + poison message, tested without RabbitMQ or MySQL.
class EmailNotificationConsumerTest {

    private NotificationLogRepository repo;
    private EmailNotificationConsumer consumer;

    @BeforeEach
    void setUp() {
        repo = mock(NotificationLogRepository.class);
        consumer = new EmailNotificationConsumer(repo, new ObjectMapper().registerModule(new JavaTimeModule()));
    }

    private Message msg(String text) {
        String json = "{\"eventId\":\"e1\",\"eventType\":\"LEAVE_APPLIED\",\"schemaVersion\":1,\"aggregateType\":\"LEAVE\","
                + "\"aggregateId\":1,\"employeeId\":2,\"message\":\"" + text + "\",\"correlationId\":\"c1\","
                + "\"occurredAt\":\"2026-12-19T10:00:00Z\"}";
        return MessageBuilder.withBody(json.getBytes(StandardCharsets.UTF_8)).build();
    }

    @Test
    void newEvent_isSavedOnce() {
        when(repo.existsByEventId("e1")).thenReturn(false);
        consumer.onMessage(msg("hello"));
        verify(repo).save(any(NotificationLog.class));
    }

    @Test
    void duplicateEvent_isIgnored() {
        when(repo.existsByEventId("e1")).thenReturn(true);
        consumer.onMessage(msg("hello"));
        verify(repo, never()).save(any(NotificationLog.class));
    }

    @Test
    void forceFailMessage_throws_soRabbitRetriesAndDeadLetters() {
        assertThrows(IllegalStateException.class, () -> consumer.onMessage(msg("[FORCE_FAIL] test")));
        verify(repo, never()).save(any(NotificationLog.class));
    }

    @Test
    void invalidJson_throws() {
        Message bad = MessageBuilder.withBody("not-json".getBytes(StandardCharsets.UTF_8)).build();
        assertThrows(IllegalArgumentException.class, () -> consumer.onMessage(bad));
    }
}
