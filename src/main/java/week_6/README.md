# Week 6 — Employee & HR Management (Week 5 carry-forward) + Microservices

Week 6 starts with the complete Week 5 HR application copied into this folder. The package is renamed from `week_5` to `week_6` throughout the Java source, including imports and references between config, controller, DTO, model, repository, security and service classes. The business behaviour is intentionally retained.

## Week 6 HR application

- Java package: `week_6`
- Main class: `week_6.Main`
- Port: `8083` (Week 5 remains on `8082`)
- MySQL database: `week6db` (Week 5 remains on `week5db`)
- Flyway migration location: `classpath:week_6/resources/db/migration/mysql`
- Kafka consumer group: `week6-hr-analytics`
- RabbitMQ exchange and queue: `week6.notifications.exchange` and `week6.notifications.queue`
- Redis cache keys use the `week6::` prefix (set in the Week 6 copy of Redis cache configuration).

The Week 6 root-level source files are a separate copy, not imports of Week 5 classes. This means Week 5 and Week 6 can be edited independently.

## 1. Create the Week 6 database

In MySQL:

```sql
CREATE DATABASE week6db;
```

The default local credentials are `root/root`. Override with `DB_USERNAME` and `DB_PASSWORD` if needed.

## 2. Start Week 6 brokers

From the repository root:

```powershell
docker compose -f src/main/java/week_6/docker-compose.yml up -d
```

Week 6 uses dedicated container and volume names (`week6-rabbitmq`, `week6-kafka`, `week6-rabbitmq-data`, `week6-kafka-data`). It uses the same local broker ports as Week 5, so stop Week 5's RabbitMQ/Kafka containers before starting these if they are already running.

RabbitMQ Management UI: http://localhost:15672 (local demo credentials: guest / guest).

## 3. Run the Week 6 HR application

From the repository root:

```powershell
mvn spring-boot:run "-Dspring-boot.run.main-class=week_6.Main"
```

Base URL: http://localhost:8083

Login: `admin / admin123` or `reader / reader123`.

Swagger UI: http://localhost:8083/swagger-ui.html

## 4. Verify the carried-forward features

- Employee CRUD, filtering, sorting and pagination.
- Department CRUD and Redis caching.
- Attendance CRUD.
- JWT login and role-based access.
- Audit logging.
- Leave application, approval and rejection.
- Payroll generation with unpaid-leave deductions.
- Kafka employee, leave and payroll domain events.
- RabbitMQ leave and payroll notification messages.
- Flyway-managed MySQL schema.

Kafka topics remain `employee-events`, `leave-events`, and `payroll-events`; the Week 6 consumer group is separate from Week 5.

## 5. Week 6 microservices additions

The separate Maven multi-module project in this folder adds:

- `discovery-server/` — Eureka registry on port 8761.
- `api-gateway/` — API Gateway on port 8080.
- `employee-service/` — Employee service on port 8081 with its own H2 database.
- `department-service/` — Department service on port 8082 (a second instance can run on 8084), with its own H2 database.
- `hr-management-core/` — an additional isolated Week 5 baseline module retained as a reference.
- `pom.xml` — Week 6 multi-module Maven aggregator.

Build the Week 6 microservice modules:

```powershell
mvn -f src/main/java/week_6/pom.xml clean verify
```

These modules demonstrate Eureka discovery, Gateway routing, client-side load balancing, service-to-service calls, Resilience4j fallback and correlation-ID propagation. The Employee/Department service modules are the first architecture demonstrations; they are not yet a complete decomposition of all HR domains.

## Important separation

Week 5's Java packages, configuration, database, cache namespace, messaging group and broker exchange/queue remain unchanged. Week 6's direct HR application is the independently renamed copy under the `week_6` package. The nested `hr-management-core` module remains a separate reference baseline with its original `week_5` package.
