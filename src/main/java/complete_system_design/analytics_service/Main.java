package complete_system_design.analytics_service;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

import java.util.Arrays;

// analytics-service: reads Kafka events and keeps live statistics in Redis. It has NO SQL database.
//
// Why the excludes: the root pom of this training repo has JPA, Flyway and the MySQL driver on the classpath for ALL
// weeks. Without these excludes Spring Boot would try to create a DataSource and fail with
// "Failed to determine a suitable driver class". (With one pom per service this problem would not exist; it is the
// price of the single shared pom.)
@SpringBootApplication(excludeName = {
        "org.springframework.boot.autoconfigure.jdbc.DataSourceAutoConfiguration",
        "org.springframework.boot.autoconfigure.orm.jpa.HibernateJpaAutoConfiguration",
        "org.springframework.boot.autoconfigure.flyway.FlywayAutoConfiguration",
        "org.springframework.boot.autoconfigure.security.servlet.UserDetailsServiceAutoConfiguration"
})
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
        copy[args.length] = "--spring.config.location=classpath:/complete_system_design/analytics_service/resources/";
        return copy;
    }
}
