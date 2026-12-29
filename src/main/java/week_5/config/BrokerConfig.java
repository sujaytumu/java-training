package week_5.config;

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
//RabbitMQ:
//        - Spring Boot publishes a notification message.
//        - RabbitMQ receives it through an exchange.
//        - The exchange checks the routing key & sends msg to the matching queue.
@Configuration
@EnableRabbit//enables rabbit & kafka
@EnableKafka
public class BrokerConfig {
    //Durable == exchange survives a RabbitMQ restart(durable=true, exchnage defn not deletes after restart
    public static final String EXCHANGE = "week5.notifications.exchange";

    public static final String QUEUE = "week5.notifications.queue";
    public static final String ROUTING_KEY = "notification.created";

    @Bean
    //Direct Exchange: routes msgs by matching msgs routing key exactly with the queue's binding key.
    DirectExchange notificationExchange() {
        return new DirectExchange(EXCHANGE, true, false);
    }
    //Durable True== exchange survives a RabbitMQ restart(durable=true, exchnage defn not deletes after restart
    //RabbitMQ =false does not automatically delete the exchange in that situation.
    @Bean
    Queue notificationQueue() {
        return new Queue(QUEUE, true);
    }

    @Bean
    //connect exchange && queue...if key matches, then only route the queue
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
        //replicas: stores each partition(1-emp,1-pay,1-leave) copy once
    }

    @Bean
    NewTopic payrollEventsTopic(@Value("${app.messaging.kafka.payroll-topic:payroll-events}") String name) {
        return TopicBuilder.name(name).partitions(3).replicas(1).build();
    }

}
