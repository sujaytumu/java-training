package complete_system_design.analytics_service.config;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.annotation.EnableKafka;
import org.springframework.kafka.config.TopicBuilder;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.listener.DeadLetterPublishingRecoverer;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.util.backoff.FixedBackOff;

// Error handling for the Kafka listener:
//   a record fails -> retry 3 times, 1 second apart -> then publish it to <topic>.DLT and MOVE ON.
// Without this, one bad record would block its partition forever (the consumer would retry it endlessly).
@Configuration
@EnableKafka
public class KafkaConfig {

    @Bean
    DefaultErrorHandler kafkaErrorHandler(KafkaTemplate<String, String> template) {
        // DeadLetterPublishingRecoverer sends the failed record to "<original topic>.DLT", SAME partition number.
        DeadLetterPublishingRecoverer recoverer = new DeadLetterPublishingRecoverer(template);
        DefaultErrorHandler handler = new DefaultErrorHandler(recoverer, new FixedBackOff(1000L, 3L));
        // Invalid JSON will never become valid on retry, so send it straight to the DLT.
        handler.addNotRetryableExceptions(IllegalArgumentException.class);
        return handler;
    }

    // Source topics are created by hr-core / payroll-service too; declaring them here lets this service start first.
    @Bean
    NewTopic employeeEvents() {
        return TopicBuilder.name("employee-events").partitions(3).replicas(1).build();
    }

    @Bean
    NewTopic leaveEvents() {
        return TopicBuilder.name("leave-events").partitions(3).replicas(1).build();
    }

    @Bean
    NewTopic payrollEvents() {
        return TopicBuilder.name("payroll-events").partitions(3).replicas(1).build();
    }

    // The DLT must have at least as many partitions as the source topic (records keep their partition number).
    @Bean
    NewTopic employeeEventsDlt() {
        return TopicBuilder.name("employee-events.DLT").partitions(3).replicas(1).build();
    }

    @Bean
    NewTopic leaveEventsDlt() {
        return TopicBuilder.name("leave-events.DLT").partitions(3).replicas(1).build();
    }

    @Bean
    NewTopic payrollEventsDlt() {
        return TopicBuilder.name("payroll-events.DLT").partitions(3).replicas(1).build();
    }
}
