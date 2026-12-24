package complete_system_design.notification_service;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

import java.util.Arrays;

// notification-service: consumes RabbitMQ messages and "sends" notifications.
// It owns its own database (csd_notification). It never reads hr-core's tables.
// UserDetailsServiceAutoConfiguration is excluded: this service has no users, it only trusts the JWT from hr-core.
@SpringBootApplication(excludeName = "org.springframework.boot.autoconfigure.security.servlet.UserDetailsServiceAutoConfiguration")
public class Main {
    public static void main(String[] args) {
        SpringApplication.run(Main.class, withConfigLocation(args));
    }

    // Same trick as the week folders: read application.properties from this service's own folder.
    private static String[] withConfigLocation(String[] args) {
        boolean has = Arrays.stream(args).anyMatch(a -> a.startsWith("--spring.config.location="));
        if (has) {
            return args;
        }
        String[] copy = Arrays.copyOf(args, args.length + 1);
        copy[args.length] = "--spring.config.location=classpath:/complete_system_design/notification_service/resources/";
        return copy;
    }
}
