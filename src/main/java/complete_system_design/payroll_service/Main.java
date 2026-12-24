package complete_system_design.payroll_service;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

import java.util.Arrays;

// payroll-service: extracted from hr-core. It owns payroll_records in its own database (csd_payroll).
// It cannot read hr-core's tables, so it asks hr-core over REST for the salary and unpaid leave days (HrCoreClient),
// and it announces "payroll generated" through its own outbox (Kafka + RabbitMQ).
@SpringBootApplication(excludeName = "org.springframework.boot.autoconfigure.security.servlet.UserDetailsServiceAutoConfiguration")
@EnableScheduling // OutboxPublisher
public class Main {
    public static void main(String[] args) {
        SpringApplication.run(Main.class, withConfigLocation(args));
    }

    private static String[] withConfigLocation(String[] args) {
        boolean has = Arrays.stream(args).anyMatch(a -> a.startsWith("--spring.config.location="));
        if (has) {
            return args;
        }
        String[] copy = Arrays.copyOf(args, args.length + 1);
        copy[args.length] = "--spring.config.location=classpath:/complete_system_design/payroll_service/resources/";
        return copy;
    }
}
