package week_3.config;

import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.context.annotation.Scope;

import java.time.Clock;

@Configuration
public class AppConfig {
    @Bean
    @Primary
    public Clock systemClock() {
        return Clock.systemUTC();
    }

    @Bean("businessClock")
    public Clock businessClock() {
        return Clock.systemDefaultZone();
    }

    @Bean
    @ConditionalOnMissingBean(name = "featureDescription")
    public String featureDescription() {
        return "Default employee API";
    }

    @Bean
    @ConditionalOnProperty(prefix = "app.features", name = "attendance", havingValue = "true", matchIfMissing = true)
    public AttendanceFeature attendanceFeature() {
        return new AttendanceFeature(true);
    }

    public record AttendanceFeature(boolean enabled) {
    }
}