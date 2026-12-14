# Week 5 – Kafka and RabbitMQ with the Week 4 HR Backend

Week 5 is a separate runnable application that reuses the existing Week 4 Employee & HR Management controllers, services, repositories, entities, security and Redis caching. It adds Kafka and RabbitMQ messaging around successful Week 4 service operations.

- Week 4 source files are unchanged.
- Week 5 lives alongside Week 3 and Week 4 at `src/main/java/week_5`.
- Week 5 uses port `8082` and database `week5db`.
- Week 5 Redis keys use the `week5::` prefix so both applications can use the same Redis server without cache collisions.
- The root Maven project and Java 21 are shared.

## Why Week 5 reuses Week 4

The Week 5 main class scans the existing `week_4` backend and the new `week_5` messaging package. An AOP aspect observes successful Employee, Leave and Payroll service operations. This keeps the original Week 4 files untouched and avoids maintaining duplicate business logic.

## RabbitMQ – background notifications

Leave application, leave decision and payroll generation operations publish notification messages after the MySQL transaction commits.

```text
Week 4 LeaveService / PayrollService
                |
                v
       Week 5 HrMessagingAspect
                |
                v
       Spring application event
                |
         AFTER_COMMIT + async
                |
                v
       RabbitMQ Direct Exchange
                |
                v
       week5.notifications.queue
                |
                v
       RabbitNotificationConsumer
```

The consumer currently logs the JSON notification. Actual email-provider integration is intentionally not configured.

## Kafka – domain-event streams

| Topic | Events |
|---|---|
| `employee-events` | EMPLOYEE_CREATED, EMPLOYEE_UPDATED, EMPLOYEE_DELETED |
| `leave-events` | LEAVE_APPLIED, LEAVE_APPROVED, LEAVE_REJECTED |
| `payroll-events` | PAYROLL_GENERATED |

Each topic has three partitions and one replica for the local single-broker setup. The Kafka key is `AGGREGATE_TYPE:aggregateId`, so events for the same aggregate are routed to the same partition. The `week5-hr-analytics` consumer group reads all three topics.

## Run

1. Open the repository root as the Maven project in IntelliJ and use JDK 21.
2. Start RabbitMQ and Kafka from the repository root:

```bash
docker compose -f src/main/java/week_5/docker-compose.yml up -d
```

3. Create a separate MySQL database:

```sql
CREATE DATABASE week5db;
```

4. Configure `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`; optional overrides are `REDIS_HOST`, `REDIS_PORT`, `RABBITMQ_HOST`, `RABBITMQ_PORT` and `KAFKA_BOOTSTRAP_SERVERS`.
5. Run `week_5.Main` in IntelliJ, or from the repository root:

```bash
mvn spring-boot:run -Dspring-boot.run.main-class=week_5.Main
```

Base URL: `http://localhost:8082`

RabbitMQ Management UI: `http://localhost:15672` (local demo login: guest / guest). Kafka bootstrap server: `localhost:9092`.

## Verify

Use the same Week 4 API endpoints and JWT flow, but on port 8082.

- Create an employee to publish an event to `employee-events`.
- Apply for leave to publish a Kafka event and RabbitMQ notification.
- Approve/reject leave to publish the matching event and notification.
- Generate payroll to publish a Kafka event and RabbitMQ notification.
- Inspect application logs and the RabbitMQ Management UI.

Read Kafka events from the container:

```bash
docker exec -it week5-kafka /opt/kafka/bin/kafka-console-consumer.sh --bootstrap-server localhost:9092 --topic employee-events --from-beginning
docker exec -it week5-kafka /opt/kafka/bin/kafka-console-consumer.sh --bootstrap-server localhost:9092 --topic leave-events --from-beginning
docker exec -it week5-kafka /opt/kafka/bin/kafka-console-consumer.sh --bootstrap-server localhost:9092 --topic payroll-events --from-beginning
```

## Reliability notes

- `@TransactionalEventListener(AFTER_COMMIT)` prevents publishing an event for a transaction that rolls back.
- This is not yet the Transactional Outbox Pattern. If MySQL commits and the broker is unavailable, the event may still be lost. A durable outbox table and retry publisher are the next reliability exercise.
- Consumers currently demonstrate receipt and logging. Durable idempotency, retries, dead-letter queues and real email delivery are follow-up exercises.
- Week 4 source files and migration scripts are not modified.
