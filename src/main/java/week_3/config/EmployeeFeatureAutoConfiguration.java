package week_3.config;

import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;

/**
 * Example of application-provided autoconfiguration registered through
 * META-INF/spring/org.springframework.boot.autoconfigure.AutoConfiguration.imports.
 */
@AutoConfiguration
@ConditionalOnProperty(prefix = "app.features", name = "welcome-banner", havingValue = "true")
public class EmployeeFeatureAutoConfiguration {
    @Bean
    @ConditionalOnMissingBean
    WelcomeBanner welcomeBanner() {
        return new WelcomeBanner("Welcome to Employee API");
    }

    public record WelcomeBanner(String message) {
    }
}