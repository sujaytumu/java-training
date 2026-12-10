package week_4.security;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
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
//securityconfig defines the security rules for appln.
@Configuration
public class SecurityConfig {
    @Bean
    //hash pass(Bcrypt for one way,not reverse)
    //bcrypt is one of method in PassEncoder abstratc cls(can chnage later)
    PasswordEncoder encoder() {
        return new BCryptPasswordEncoder();
    }
    //imported
//    @Bean
//    UserDetailsService users(PasswordEncoder e) {
//        return new InMemoryUserDetailsManager(User.withUsername("admin").password(e.encode("admin123")).roles("ADMIN", "USER").build(), User.withUsername("reader").password(e.encode("reader123")).roles("USER").build());
//    }

    @Bean
    UserDetailsService users(PasswordEncoder e) {
        //stores user details in appln memory(not sql)
        return new InMemoryUserDetailsManager(
                User.withUsername("admin")
                        .password(e.encode("admin123"))//e bean DI into users() method
                        .roles("ADMIN", "USER")//ROLE_ADMIN
                        .build(),//builder

                User.withUsername("reader")
                        .password(e.encode("reader123"))
                        .roles("USER")
                        .build()
        );
    }

    @Bean
    //co-ordinates auth...verifies login creds
    AuthenticationManager authenticationManager(AuthenticationConfiguration c) throws Exception {
        return c.getAuthenticationManager();
    }

    @Bean
    //req from postmanm comes to securityfilter before cont
    SecurityFilterChain chain(HttpSecurity h, JwtFilter f) throws Exception {
        //disabled csrf=Cross-Site Request Forgery., used only cors
        h.csrf(c -> c.disable()).cors(c -> c.configurationSource(corsSource())).sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(a -> a.requestMatchers("/api/v1/auth/login", "/swagger-ui/**", "/v3/api-docs/**", "/actuator/health", "/h2-console/**").permitAll()
                        .anyRequest().authenticated())
        //controls when an un-authenticated request tries to access a protected resource.
        .exceptionHandling(e -> e.authenticationEntryPoint(new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED)))//rest erros throw 401
                .headers(x -> x.frameOptions(y -> y.sameOrigin())).addFilterBefore(f, UsernamePasswordAuthenticationFilter.class);
        return h.build();
    }

    @Bean
    //cross-origin-resource-sharing
    CorsConfigurationSource corsSource() {
        CorsConfiguration c = new CorsConfiguration();
        c.setAllowedOrigins(List.of("http://localhost:3000"));
        c.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));//options: fro pre-ask backend about req
        c.setAllowedHeaders(List.of("Authorization", "Content-Type", "Idempotency-Key"));
        UrlBasedCorsConfigurationSource s = new UrlBasedCorsConfigurationSource();
        s.registerCorsConfiguration("/**", c);
        return s;
    }
}