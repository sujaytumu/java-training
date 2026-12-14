package week_5;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.SpringBootConfiguration;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.autoconfigure.domain.EntityScan;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.FilterType;
import org.springframework.core.Ordered;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.transaction.annotation.EnableTransactionManagement;

@SpringBootConfiguration
@EnableAutoConfiguration
@ComponentScan(
        basePackages = {"week_4", "week_5"},
        excludeFilters = @ComponentScan.Filter(
                type = FilterType.ASSIGNABLE_TYPE,
                classes = week_4.Main.class
        )
)
@EntityScan(basePackages = "week_4.model")
@EnableJpaRepositories(basePackages = "week_4.repo")
@EnableMethodSecurity
@EnableAsync
@EnableCaching
@EnableTransactionManagement(order = Ordered.HIGHEST_PRECEDENCE)
public class Main {
    public static void main(String[] args) {
        SpringApplication.run(Main.class, withConfigLocation(args));
    }

    private static String[] withConfigLocation(String[] args) {
        for (String arg : args) {
            if (arg.startsWith("--spring.config.location=")
                    || arg.startsWith("--spring.config.additional-location=")) {
                return args;
            }
        }
        String[] configuredArgs = java.util.Arrays.copyOf(args, args.length + 1);
        configuredArgs[args.length] = "--spring.config.location=classpath:/week_5/resources/";
        return configuredArgs;
    }
}
