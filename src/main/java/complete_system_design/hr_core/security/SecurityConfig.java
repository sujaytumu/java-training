
package complete_system_design.hr_core.security;

import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.List;

// Defines the security rules for the application.
@Configuration
public class SecurityConfig {

    @Bean
    PasswordEncoder encoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    UserDetailsService users(PasswordEncoder e) {
        // Stores user details in application memory, not in SQL.
        return new InMemoryUserDetailsManager(
                User.withUsername("admin")
                        .password(e.encode("admin123"))
                        .roles("ADMIN", "USER")
                        .build(),

                User.withUsername("reader")
                        .password(e.encode("reader123"))
                        .roles("USER")
                        .build()
        );
    }

    @Bean
    AuthenticationManager authenticationManager(
            AuthenticationConfiguration c) throws Exception {
        return c.getAuthenticationManager();
    }

    // Register JwtFilter only inside Spring Security, not as a separate servlet filter.
    @Bean
    FilterRegistrationBean<JwtFilter> jwtFilterRegistration(JwtFilter filter) {
        FilterRegistrationBean<JwtFilter> registration = new FilterRegistrationBean<>(filter);
        registration.setEnabled(false);
        return registration;
    }

    // CSD Phase 6: same for the internal API key filter.
    @Bean
    FilterRegistrationBean<InternalApiKeyFilter> internalKeyFilterRegistration(InternalApiKeyFilter filter) {
        FilterRegistrationBean<InternalApiKeyFilter> registration = new FilterRegistrationBean<>(filter);
        registration.setEnabled(false);
        return registration;
    }

    // Prevents Spring Boot from registering JwtFilter twice.
    // JwtFilter will be registered only inside Spring Security.
//    @Bean
//    FilterRegistrationBean<JwtFilter> jwtFilterRegistration(JwtFilter filter) {
//        FilterRegistrationBean<JwtFilter> registration =
//                new FilterRegistrationBean<>(filter);
//
//        registration.setEnabled(false);
//        return registration;
//    }

    @Bean
    SecurityFilterChain chain(HttpSecurity h, JwtFilter f, InternalApiKeyFilter internalKey) throws Exception {
        h.csrf(c -> c.disable())
                .cors(c -> c.configurationSource(corsSource()))
                .sessionManagement(s ->
                        s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(a -> a
                        .requestMatchers(
                                "/api/v1/auth/login",
                                "/swagger-ui/**",
                                "/v3/api-docs/**",
                                "/actuator/health",
                                "/h2-console/**"
                        ).permitAll()
                        // CSD Phase 6: /internal/** is for other services only (X-Internal-Key header).
                        .requestMatchers("/internal/**").hasRole("INTERNAL")
                        .anyRequest().authenticated()
                )
                // 401: no valid authentication.
                // 403: authenticated but not authorized.
                .exceptionHandling(e -> e
                        .authenticationEntryPoint(
                                new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED))
                        .accessDeniedHandler((req, res, ex) ->
                                res.sendError(HttpStatus.FORBIDDEN.value()))
                )
                .headers(x -> x.frameOptions(y -> y.sameOrigin()))
                .addFilterBefore(f, UsernamePasswordAuthenticationFilter.class)
                .addFilterBefore(internalKey, UsernamePasswordAuthenticationFilter.class);

        return h.build();
    }

    @Bean
    CorsConfigurationSource corsSource() {
        CorsConfiguration c = new CorsConfiguration();
        c.setAllowedOrigins(List.of("http://localhost:3000"));
        c.setAllowedMethods(List.of(
                "GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"
        ));
        c.setAllowedHeaders(List.of(
                "Authorization", "Content-Type", "Idempotency-Key"
        ));

        UrlBasedCorsConfigurationSource s =
                new UrlBasedCorsConfigurationSource();

        s.registerCorsConfiguration("/**", c);
        return s;
    }
}
