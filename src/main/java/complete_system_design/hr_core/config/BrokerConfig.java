package complete_system_design.hr_core.config;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.DirectExchange;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.rabbit.annotation.EnableRabbit;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.annotation.EnableKafka;
import org.springframework.kafka.config.TopicBuilder;

@Configuration
@EnableRabbit
@EnableKafka
public class BrokerConfig {
    public static final String EXCHANGE = "csd.notifications.exchange";
    public static final String QUEUE = "csd.notifications.queue";
    public static final String ROUTING_KEY = "notification.created";

    // CSD Phase 4: the outbox now publishes here. A TOPIC exchange routes by pattern:
    // routing key leave.applied matches the binding leave.* ; payroll.generated matches payroll.generated ; # matches everything.
    // The queues and bindings are declared by notification-service; hr-core only needs the exchange to exist.
    public static final String HR_EXCHANGE = "csd.hr.exchange";

    @Bean
    TopicExchange hrExchange() {
        return new TopicExchange(HR_EXCHANGE, true, false);
    }

    // Old Week 5 direct exchange + queue below are kept for reference. Nothing is published to them any more.

    @Bean
    DirectExchange notificationExchange() {
        return new DirectExchange(EXCHANGE, true, false);
    }

    @Bean
    Queue notificationQueue() {
        return new Queue(QUEUE, true);
    }

    @Bean
    Binding notificationBinding(Queue notificationQueue, DirectExchange notificationExchange) {
        return BindingBuilder.bind(notificationQueue).to(notificationExchange).with(ROUTING_KEY);
    }

    @Bean
    NewTopic employeeEventsTopic(@Value("${app.messaging.kafka.employee-topic:employee-events}") String name) {
        return TopicBuilder.name(name).partitions(3).replicas(1).build();
    }

    @Bean
    NewTopic leaveEventsTopic(@Value("${app.messaging.kafka.leave-topic:leave-events}") String name) {
        return TopicBuilder.name(name).partitions(3).replicas(1).build();
    }

    @Bean
    NewTopic payrollEventsTopic(@Value("${app.messaging.kafka.payroll-topic:payroll-events}") String name) {
        return TopicBuilder.name(name).partitions(3).replicas(1).build();
    }
}
