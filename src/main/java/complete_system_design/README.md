# Complete System Design: HR platform with Redis, RabbitMQ, Kafka and microservices

Full guide (concepts, flows, phases, labs, failure lab, 10-step demo): see `README.pdf` in this folder.

Base: `week_5` (which contains week_3 and week_4). The week folders and days 1 to 10 are not modified.
Every changed line in `hr_core` is marked with a `CSD Phase N` comment; the old Week 5 line stays next to it.

## Services
| Service | Port | Database | What it does |
|---|---|---|---|
| `hr_core` | 8111 | `csd_hr` | Full week_5 app + JWT jti/roles, Redis features, transactional outbox, `/internal` API |
| `payroll_service` | 8112 | `csd_payroll` | Payroll extracted from hr-core; calls hr-core over REST (timeouts + retry); own outbox |
| `notification_service` | 8113 | `csd_notification` | RabbitMQ consumer with retry, dead-letter queue, idempotency |
| `analytics_service` | 8114 | none (Redis) | Kafka consumer group, DLT, idempotency, live statistics in Redis |

## Status
- [x] Phase 0: hr_core copy of week_5, infra compose, pom resources
- [x] Phase 1: JWT `jti` + `roles`, correlation id, unified error handling
- [x] Phase 2: Redis login rate limit, logout blacklist, payroll lock, fail-open cache
- [x] Phase 3: transactional outbox (`GET /api/v1/outbox`)
- [x] Phase 4: notification-service (topic exchange, retry, DLQ, idempotent consumer)
- [x] Phase 5: analytics-service (Kafka consumer group, DLT, Redis hash/list/sorted set)
- [x] Phase 6: payroll-service extraction (`app.payroll.local-enabled` switch in hr-core)
- [x] Phase 7: graceful shutdown, health, 5 unit tests (`mvn test`)

Written without a Maven build available: run `mvn test` and start the services once, then send the first error if anything fails.

## Run
```
docker compose -f src/main/java/complete_system_design/docker-compose.yml up -d
-- run src/main/java/complete_system_design/create-databases.sql in MySQL
mvn spring-boot:run -Dspring-boot.run.main-class=complete_system_design.hr_core.Main
mvn spring-boot:run -Dspring-boot.run.main-class=complete_system_design.notification_service.Main
mvn spring-boot:run -Dspring-boot.run.main-class=complete_system_design.analytics_service.Main
mvn spring-boot:run -Dspring-boot.run.main-class=complete_system_design.payroll_service.Main
```
Infra ports: Redis 6380, RabbitMQ 5673 (UI 15673), Kafka 9094.
Login: admin / admin123 (ADMIN, USER), reader / reader123 (USER).
All services must share `JWT_SECRET`; hr-core and payroll-service must share `INTERNAL_API_KEY`.
