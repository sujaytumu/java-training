# Week 6 — Microservices Control Plane & HR Services

Week 6 is a **standalone Maven multi-module project** under `src/main/java/week_6/`, alongside the existing `week_3`, `week_4`, and `week_5` folders. The root `pom.xml` and all previous week folders remain untouched. The complete Week 5 HR application is copied into `hr-management-core/` as the Week 6 business-function baseline; its Week 6 copy uses port 8091 and database `week6db`.

## Architecture

```text
                         Eureka Registry :8761
                         (service discovery)
                                  ^
                                  | registration + heartbeat
                                  |
Postman -> API Gateway :8080 -----+----------------------+
             |                    |                      |
             | lb://employee      | lb://department      |
             v                    v                      v
       Employee Service :8081   Department :8082       Department :8084
             |                    ^                      ^
             | Load-balanced      |                      |
             | RestClient         +----------------------+
             |
        Employee H2 DB                       Department H2 DB (per instance)
```

Employee and Department own separate databases. Employee stores only a `departmentId`; it never creates a cross-service JPA relationship or foreign key.

## Complete Week 5 carry-forward

`hr-management-core/` contains all 46 tracked Week 5 files: the full HR API (Employee, Department, Attendance, Leave and Payroll), JWT/security, Redis, Kafka, RabbitMQ, audit, Flyway migrations, and broker Compose configuration. The original Week 5 directory is unchanged. The copied app retains its `week_5` Java package and is independently buildable.

Build it directly:

```powershell
mvn -f src/main/java/week_6/hr-management-core/pom.xml clean verify
mvn -f src/main/java/week_6/hr-management-core/pom.xml spring-boot:run
```

It uses port 8091 and `week6db`, so it can run beside the original Week 5 app. This is the complete Week 5 app carried forward; the smaller Employee/Department service modules below are the first microservice architecture demonstrations, not yet a full extraction of every HR domain.

## Stack

Java 21 · Spring Boot 3.5.15 · Spring Cloud 2025.0.3 · Eureka · Spring Cloud Gateway · Spring Cloud LoadBalancer · Resilience4j · JDBC · H2 · Actuator.

## Ports

| Service | Port |
|---|---:|
| Eureka Discovery Server | 8761 |
| API Gateway | 8080 |
| Employee Service | 8081 |
| Department Service instance 1 | 8082 |
| Department Service instance 2 | 8084 |

## IntelliJ setup

1. Keep the repository root open as usual.
2. Open `src/main/java/week_6/pom.xml` and select **Add as Maven Project** (or open it in a separate IntelliJ window).
3. Set JDK 21.
4. Do not modify the root pom.xml. Week 6 owns its dependency versions and build.

## Build

Run from repository root:

```powershell
mvn -f src/main/java/week_6/pom.xml clean verify
```

## Start services

Run each command in a separate terminal from repository root.

**Terminal 1 — Eureka**

```powershell
mvn -f src/main/java/week_6/pom.xml -pl discovery-server spring-boot:run
```

**Terminal 2 — Department Service**

```powershell
mvn -f src/main/java/week_6/pom.xml -pl department-service spring-boot:run
```

**Terminal 3 — Employee Service**

```powershell
mvn -f src/main/java/week_6/pom.xml -pl employee-service spring-boot:run
```

**Terminal 4 — API Gateway**

```powershell
mvn -f src/main/java/week_6/pom.xml -pl api-gateway spring-boot:run
```

Eureka dashboard: http://localhost:8761

### Start a second Department Service instance

Open another terminal:

```powershell
$env:SERVER_PORT="8084"
mvn -f src/main/java/week_6/pom.xml -pl department-service spring-boot:run
```

Both instances seed the same demo departments in their own in-memory databases. Wait until both appear in Eureka.

## Normal API walkthrough

Use the gateway as the client entry point: `http://localhost:8080`.

**List departments**

```http
GET http://localhost:8080/api/v1/departments
```

Repeat this with two Department instances running. Compare `instanceId` to see client-side load balancing.

**List employees**

```http
GET http://localhost:8080/api/v1/employees
```

Two employees are seeded automatically. Their department information is fetched remotely, not joined through a local database relationship.

**Create employee**

```http
POST http://localhost:8080/api/v1/employees
Content-Type: application/json

{
  "employeeCode": "EMP-2001",
  "fullName": "Ananya Rao",
  "email": "ananya.rao@example.com",
  "departmentId": 1,
  "salary": 85000
}
```

The employee service checks the department through service discovery before writing to its own database.

## Manager-ready demonstrations

### Demo 1 — Service discovery + dynamic load balancing

1. Run Department Service on 8082 and 8084.
2. Confirm both registrations in Eureka.
3. Repeat `GET /api/v1/departments` through the gateway.
4. Compare `instanceId` in the response.
5. Stop one instance and continue sending requests.
6. Explain logical service names, Eureka heartbeats and client-side load balancing.

**Proof:** No service IP or port is hardcoded in the gateway route.

### Demo 2 — Circuit breaker + graceful degradation

Use only one Department instance for deterministic results.

1. Call `GET http://localhost:8080/api/v1/employees/1` once.
2. Enable the department failure switch:

```http
POST http://localhost:8082/api/v1/demo/failure?enabled=true
```

3. Call the employee GET endpoint at least four times.
4. The Department endpoint returns 503. After the configured failure threshold, the employee response exposes a department object with `status: DEGRADED` and `instanceId: CIRCUIT-BREAKER-FALLBACK`.
5. Inspect Employee Service logs for CircuitBreaker transitions.
6. Restore the dependency:

```http
POST http://localhost:8082/api/v1/demo/failure?enabled=false
```

7. Wait for the ten-second open-state window and retry to observe recovery.

**Proof:** A dependency outage does not have to take down every upstream read endpoint. The fallback is explicit in the API response.

### Demo 3 — Gateway route misconfiguration

1. Verify `GET /api/v1/employees` works through port 8080.
2. Temporarily change the employee route predicate in `GatewayRoutes.java` from `/api/v1/employees/**` to `/wrong/employees/**`.
3. Restart Gateway and call the original URL: observe 404.
4. Restore the route and restart.

**Proof:** A healthy service can still be unreachable due to a gateway route/predicate mistake.

### Demo 4 — Correlation ID across services

1. Send `X-Correlation-Id: WEEK6-DEMO-001` with a request.
2. Inspect gateway logs and the service response.
3. Check the response header and JSON response.
4. Repeat without the header; Gateway generates a UUID.

**Proof:** One request identifier follows a request across service boundaries.

## Health and dashboards

- Eureka: http://localhost:8761
- Gateway health: http://localhost:8080/actuator/health
- Gateway routes: http://localhost:8080/actuator/gateway/routes
- Employee health: http://localhost:8081/actuator/health
- Department health: http://localhost:8082/actuator/health

## Design notes

- Eureka is a registry, not a proxy. Clients resolve service IDs and load-balance locally.
- Gateway handles external client routing; Employee calls Department using a load-balanced RestClient.
- Each service owns its data. Cross-service JPA relationships are deliberately avoided.
- The failure switch is an unauthenticated local demo endpoint. Never expose it in production.
- H2 is in-memory; restarting a service resets its demo data.
- Circuit-breaker fallback is not a replacement for a business recovery workflow.
- The Week 6 HR core carries forward the Week 5 Kafka/RabbitMQ messaging features; the new microservice modules demonstrate synchronous service-to-service communication and discovery.

## Troubleshooting

- Start Eureka before the other services and wait for registration.
- If Gateway returns 503, confirm the target service is registered and healthy.
- If the second Department instance is missing, check port 8084 and set the environment variables in that same terminal.
- If Maven cannot resolve dependencies, build from this Week 6 parent POM and check Maven Central connectivity.
