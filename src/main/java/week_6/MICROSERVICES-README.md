# Week 6 — Microservices additions

This file documents the Week 6-only additions. The sibling folders and files at this level mirror the complete Week 5 structure exactly; see `README.md` for the copied Week 5 walkthrough.

## New services

- `discovery-server/` — Eureka registry on port 8761.
- `api-gateway/` — external entry point on port 8080.
- `employee-service/` — employee API on port 8081, with its own H2 database.
- `department-service/` — department API on port 8082 (a second instance can run on 8084), with its own H2 database.
- `pom.xml` — standalone Maven aggregator for the four Spring Cloud services and the carried-forward HR core module.

## Architecture demonstrations

1. Eureka service registration and discovery.
2. API Gateway routing by logical service ID.
3. Client-side load balancing across Department Service instances.
4. Employee-to-Department service communication without a cross-service JPA relationship.
5. Resilience4j circuit breaker and visible fallback when Department Service fails.
6. Correlation ID propagation through Gateway and downstream services.

## Build and run the microservice modules

From the repository root:

```powershell
mvn -f src/main/java/week_6/pom.xml clean verify
```

Start each service in a separate terminal:

```powershell
mvn -f src/main/java/week_6/pom.xml -pl discovery-server spring-boot:run
mvn -f src/main/java/week_6/pom.xml -pl department-service spring-boot:run
mvn -f src/main/java/week_6/pom.xml -pl employee-service spring-boot:run
mvn -f src/main/java/week_6/pom.xml -pl api-gateway spring-boot:run
```

Eureka dashboard: http://localhost:8761

## Important boundary

The Week 5 application is preserved in full as an exact sibling-level mirror, and the microservice modules are Week 6 additions. The current Employee and Department microservice modules are architecture demonstrations; they are not yet a complete decomposition of every Week 5 HR domain into independent services.
