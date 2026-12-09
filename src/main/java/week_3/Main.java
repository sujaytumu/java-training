package week_3;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;

@SpringBootApplication
@EnableMethodSecurity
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
        configuredArgs[args.length] = "--spring.config.location=classpath:/week_3/resources/";
        return configuredArgs;
    }
}