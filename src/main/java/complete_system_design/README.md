# Complete System Design: HR platform with Redis, RabbitMQ, Kafka and microservices

Full guide (concepts, flows, phases, labs): see `README.pdf` in this folder.

Base: `week_5` (which contains week_3 and week_4). Old weeks are not modified.

## Status
- [x] Phase 0: `hr_core` = full copy of week_5 (package `complete_system_design.hr_core`, port 8111, DB `csd_hr`), infra compose, pom resource entry
- [ ] Phase 1: JWT jti + roles, correlation id, error handling
- [ ] Phase 2: Redis rate limit, logout blacklist, payroll lock, fail-open cache
- [ ] Phase 3: transactional outbox
- [ ] Phase 4: notification-service (RabbitMQ retry, DLQ, idempotency)
- [ ] Phase 5: analytics-service (Kafka + Redis)
- [ ] Phase 6: payroll-service extraction
- [ ] Phase 7: health, graceful shutdown, tests

## Run Phase 0
```
docker compose -f src/main/java/complete_system_design/docker-compose.yml up -d
-- run src/main/java/complete_system_design/create-databases.sql in MySQL
mvn spring-boot:run -Dspring-boot.run.main-class=complete_system_design.hr_core.Main
```
Ports: hr-core 8111, Redis 6380, RabbitMQ 5673 (UI 15673), Kafka 9094.
