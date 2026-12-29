# Week 6 — HR Management Core (complete Week 5 carry-forward)

This module carries forward the complete Week 5 HR Management codebase so none of the HR features disappear while Week 6 adds the microservices architecture.

## What is preserved

The original Week 5 Java files are copied under `src/main/java/week_5/`, retaining their `week_5` package names. All Week 5 resource files are copied to `src/main/resources/week_5/resources/`, which matches the classpath location configured by `week_5.Main`.

Included: Employee, Department, Attendance, Leave, Payroll, JWT/security, DTOs, controllers, repositories, services, Redis caching, Kafka/RabbitMQ messaging, audit logging, Flyway migrations, properties, and broker Docker Compose.

The original Week 5 files in `src/main/java/week_5` are not modified. This is a copy for the Week 6 workspace.

## Build and run

From repository root:

```powershell
mvn -f src/main/java/week_6/hr-management-core/pom.xml clean verify
```

Create a separate MySQL database for this Week 6 carry-forward instance:

```sql
CREATE DATABASE week6db;
```

The copied Week 6 configuration already uses database `week6db`, port `8091`, and consumer group `week6-hr-analytics`. Adjust credentials with `DB_USERNAME` and `DB_PASSWORD` if needed. Week 5's original `week5db` properties remain unchanged.

Run the app:

```powershell
mvn -f src/main/java/week_6/hr-management-core/pom.xml spring-boot:run
```

The copied application defaults to port 8082 and the copied MySQL configuration; change its port to 8091 for a side-by-side run with Week 5.

## Important architecture boundary

This module is the complete Week 5 application carried forward as a working baseline. The Week 6 Eureka, API Gateway, Employee Service and Department Service modules are added alongside it. The next refactoring step is to move the actual Week 5 business capabilities into independently deployable services and replace cross-service database/JPA assumptions with service APIs. Do not mistake the small service-discovery demonstration endpoints for a completed extraction of every Week 5 domain module.
