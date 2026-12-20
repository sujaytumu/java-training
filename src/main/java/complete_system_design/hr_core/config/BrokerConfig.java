package complete_system_design.hr_core.config;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.DirectExchange;
import org.springframework.amqp.core.Queue;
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
