package com.sujay.week6.gateway.config;

import org.springframework.cloud.gateway.route.RouteLocator;
import org.springframework.cloud.gateway.route.builder.RouteLocatorBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class GatewayRoutes {
    @Bean
    RouteLocator week6Routes(RouteLocatorBuilder builder) {
        return builder.routes()
                .route("employee-service-route", route -> route
                        .path("/api/v1/employees/**")
                        .uri("lb://employee-service"))
                .route("department-service-route", route -> route
                        .path("/api/v1/departments/**")
                        .uri("lb://department-service"))
                .route("department-demo-control-route", route -> route
                        .path("/api/v1/demo/**")
                        .uri("lb://department-service"))
                .build();
    }
}
