package complete_system_design.payroll_service.config;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

// payroll-service only PUBLISHES, so it declares just what it publishes to.
@Configuration
public class BrokerConfig {
    public static final String HR_EXCHANGE = "csd.hr.exchange";

    // Same settings as in hr-core and notification-service (durable topic exchange).
    @Bean
    TopicExchange hrExchange() {
        return new TopicExchange(HR_EXCHANGE, true, false);
    }

    @Bean
    NewTopic payrollEventsTopic() {
        return TopicBuilder.name("payroll-events").partitions(3).replicas(1).build();
    }
}
