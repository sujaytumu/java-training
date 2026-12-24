package complete_system_design.notification_service.config;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.DirectExchange;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

// Declares everything this service needs in RabbitMQ (Spring creates it when the first connection opens).
//
//   hr-core outbox --> csd.hr.exchange (topic) --leave.* / payroll.generated--> notification.email.queue --> consumer
//                                              --#------------------------> notification.feed.queue  --> consumer
//   email queue, when a message is rejected --> csd.hr.dlx (direct) --email.dead--> notification.email.dlq
@Configuration
public class RabbitConfig {
    public static final String EXCHANGE = "csd.hr.exchange";
    public static final String DLX = "csd.hr.dlx";
    public static final String EMAIL_QUEUE = "notification.email.queue";
    public static final String FEED_QUEUE = "notification.feed.queue";
    public static final String DLQ = "notification.email.dlq";
    public static final String DEAD_KEY = "email.dead";

    @Bean
    TopicExchange hrExchange() {
        // must have the same settings as the one hr-core declares (durable, not auto-delete)
        return new TopicExchange(EXCHANGE, true, false);
    }

    @Bean
    DirectExchange deadLetterExchange() {
        return new DirectExchange(DLX, true, false);
    }

    @Bean
    Queue emailQueue() {
        // x-dead-letter-*: where RabbitMQ sends a message that was rejected without requeue.
        return QueueBuilder.durable(EMAIL_QUEUE)
                .withArgument("x-dead-letter-exchange", DLX)
                .withArgument("x-dead-letter-routing-key", DEAD_KEY)
                .build();
    }

    @Bean
    Queue feedQueue() {
        return QueueBuilder.durable(FEED_QUEUE).build();
    }

    @Bean
    Queue deadLetterQueue() {
        return QueueBuilder.durable(DLQ).build();
    }

    @Bean
    Binding emailLeaveBinding() {
        return BindingBuilder.bind(emailQueue()).to(hrExchange()).with("leave.*");
    }

    @Bean
    Binding emailPayrollBinding() {
        return BindingBuilder.bind(emailQueue()).to(hrExchange()).with("payroll.generated");
    }

    @Bean
    Binding feedBinding() {
        return BindingBuilder.bind(feedQueue()).to(hrExchange()).with("#");
    }

    @Bean
    Binding deadLetterBinding() {
        return BindingBuilder.bind(deadLetterQueue()).to(deadLetterExchange()).with(DEAD_KEY);
    }
}
