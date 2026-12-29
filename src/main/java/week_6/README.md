# Week 5 – Employee & HR Management with Redis, RabbitMQ and Kafka

Week 5 is a full, separately runnable copy of the Week 4 HR backend. Controllers, DTOs, entities, repositories, security, exception handling, audit logging, payroll and Redis caching are copied into the `week_5` package. Week 5 then adds messaging directly in its service layer.

- Week 4 remains unchanged.
- No AOP is used in Week 5.
- Week 5 runs on port 8082 and uses database `week5db`.
- Redis is reused from the existing Redis Docker container on port 6379. Week 5 cache keys use the `week5::` prefix to avoid colliding with Week 4.
- RabbitMQ and Kafka are started by the included Docker Compose file.

## Architecture

```text
Postman
   |
Week 5 Controller
   |
Week 5 Service
   |----------------------|
   |                      |
MySQL + Redis        MessagingService
                          |
                 after successful commit
                     /          \
                    /            \
                Kafka          RabbitMQ
             domain events    notifications
                  |                |
             Kafka consumer   Rabbit consumer
```

The service classes call `MessagingService` directly. `TransactionSynchronizationManager` registers broker publishing for the transaction's `afterCommit` callback, so a rolled-back database operation does not publish a success event. This is explicit service-layer integration, not AOP.

## Kafka topics

| Topic | Published operations |
|---|---|
| `employee-events` | Employee created, updated and deleted |
| `leave-events` | Leave applied, approved and rejected |
| `payroll-events` | Payroll generated |

The key is the aggregate type and ID (for example `EMPLOYEE:12`). Events for the same aggregate therefore map to the same partition. Each local topic has three partitions and one replica.

## RabbitMQ

Leave application, leave approval/rejection and payroll generation publish notification messages through a durable direct exchange and durable queue:

- Exchange: `week5.notifications.exchange`
- Queue: `week5.notifications.queue`
- Routing key: `notification.created`

The listener currently logs received notification JSON. It is a working consumer demonstration; actual email delivery is not configured.

## 1. Start the broker containers

You do not need to install Kafka or RabbitMQ separately. You only need Docker Desktop running.

From the repository root in PowerShell:

```powershell
docker compose -f src/main/java/week_5/docker-compose.yml up -d
```

This creates:
- `week5-rabbitmq` – RabbitMQ AMQP port 5672 and management UI port 15672.
- `week5-kafka` – Kafka broker port 9092, using KRaft (no ZooKeeper).

Redis is deliberately not included in this Compose file because Week 4 already uses your existing Redis container.

Check containers:

```powershell
docker ps
```

RabbitMQ Management UI: http://localhost:15672 (local demo credentials: guest / guest).

Check Kafka topics after Week 5 starts:

```powershell
docker exec -it week5-kafka /opt/kafka/bin/kafka-topics.sh --bootstrap-server localhost:9092 --list
```

## 2. Create the Week 5 database

In MySQL:

```sql
CREATE DATABASE week5db;
```

Set database credentials with `DB_USERNAME` and `DB_PASSWORD` if they differ from the local defaults.

## 3. Run the Week 5 application

Reload Maven in IntelliJ, then run `week_5.Main`.

Or from the repository root:

```powershell
mvn spring-boot:run -Dspring-boot.run.main-class=week_5.Main
```

Base URL: http://localhost:8082

Login and API endpoints follow the Week 4 structure, now under the Week 5 application.

## 4. Verify messaging

1. Login using the existing demo users: `admin / admin123` or `reader / reader123`.
2. Create an employee. Watch the `employee-events` topic.
3. Apply for leave. Watch `leave-events` and the RabbitMQ queue.
4. Approve or reject leave. Watch both broker outputs.
5. Generate payroll. Watch `payroll-events` and the RabbitMQ queue.

Consume Kafka messages:

```powershell
docker exec -it week5-kafka /opt/kafka/bin/kafka-console-consumer.sh --bootstrap-server localhost:9092 --topic employee-events --from-beginning
docker exec -it week5-kafka /opt/kafka/bin/kafka-console-consumer.sh --bootstrap-server localhost:9092 --topic leave-events --from-beginning
docker exec -it week5-kafka /opt/kafka/bin/kafka-console-consumer.sh --bootstrap-server localhost:9092 --topic payroll-events --from-beginning
```

## Reliability note

This demonstrates after-commit publishing, but it is not yet the Transactional Outbox Pattern. If MySQL commits and the broker is unavailable, the event can still be lost. A durable outbox table, retry mechanism, idempotent consumer and dead-letter queue are suitable next steps.
