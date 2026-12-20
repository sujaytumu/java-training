# Complete System Design: HR platform with Redis, RabbitMQ, Kafka and microservices

Full guide (concepts, flows, phases, labs, failure lab): see `README.pdf` in this folder.

Base: `week_5` (which contains week_3 and week_4). The week folders and days 1 to 10 are not modified.
Every changed line is marked with a `CSD Phase N` comment; the old Week 5 line stays next to it as a comment.

## Status
- [x] Phase 0: `hr_core` = full copy of week_5 (package `complete_system_design.hr_core`, port 8111, DB `csd_hr`), infra compose, pom resource entry
- [x] Phase 1: JWT `jti` + `roles` claims, correlation id (`X-Correlation-Id`, `%X{cid}` in logs), unified error handling
- [x] Phase 2: Redis login rate limit, logout blacklist (`POST /api/v1/auth/logout`), payroll lock, fail-open cache
- [x] Phase 3: transactional outbox (`outbox_events`, `OutboxPublisher`, `GET /api/v1/outbox`)
- [ ] Phase 4: notification-service (RabbitMQ retry, DLQ, idempotency)
- [ ] Phase 5: analytics-service (Kafka + Redis)
- [ ] Phase 6: payroll-service extraction
- [ ] Phase 7: health, graceful shutdown, tests

## Run
```
docker compose -f src/main/java/complete_system_design/docker-compose.yml up -d
-- run src/main/java/complete_system_design/create-databases.sql in MySQL
mvn spring-boot:run -Dspring-boot.run.main-class=complete_system_design.hr_core.Main
```
Ports: hr-core 8111, Redis 6380, RabbitMQ 5673 (UI 15673), Kafka 9094.
Login: admin / admin123 (ADMIN, USER), reader / reader123 (USER).
