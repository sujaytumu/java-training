# Week 3: End-to-End Employee Management Application

A runnable Spring Boot application connecting the concepts from Days 11–15 in one employee-management workflow.

## Concept-to-implementation map

| Concept                                   | Implementation                                               | Responsibility                                                               |
|-------------------------------------------|--------------------------------------------------------------|------------------------------------------------------------------------------|
| IoC and Dependency Injection              | config/, controller/, service/, repo/                        | Spring creates objects and injects dependencies                              |
| Bean scopes and lifecycle                 | config/TraceToken.java, LifecycleProbe.java                  | Demonstrate singleton/prototype scope and bean lifecycle callbacks           |
| Java configuration and qualifiers         | config/AppConfig.java, ClockConsumer.java                    | Register beans and select the required implementation                        |
| Conditional and custom auto-configuration | config/EmployeeFeatureAutoConfiguration.java                 | Register optional functionality based on configuration                       |
| AOP and proxies                           | aspect/ServiceLoggingAspect.java                             | Log service method execution around a Spring proxy                           |
| Profiles and external configuration       | resources/application*.properties, config/AppProperties.java | Switch local/dev/prod settings without changing Java code                    |
| REST and DTOs                             | controller/, dto/ApiDtos.java                                | Expose versioned HTTP endpoints without returning entities                   |
| Validation and error handling             | dto/, exception/ApiExceptionHandler.java                     | Reject invalid input and return consistent API errors                        |
| JPA relationships and queries             | model/, repo/                                                | Map Employee, Department and Attendance; query persistent data               |
| Transactions and locking                  | service/, repo/EmployeeRepository.java                       | Define transaction boundaries and demonstrate optimistic/pessimistic locking |
| N+1 query mitigation                      | repo/EmployeeRepository.java                                 | Fetch the department with the employee query using EntityGraph               |
| Database migrations and pooling           | resources/db/migration/, application.properties              | Manage schema changes with Flyway and connections with HikariCP              |
| JWT and authorization                     | security/, controller/AuthController.java                    | Authenticate requests and enforce role-based access                          |
| Automated testing                         | test/                                                        | Test service behavior, idempotency and the security request flow             |

## End-to-end flow

1. Spring Boot starts and creates the application context.
2. Configuration classes register application beans; component scanning discovers controllers, services and
   repositories.
3. A client logs in through AuthController and receives a signed JWT.
4. JwtFilter validates the bearer token and Spring Security checks the user's role.
5. EmployeeController receives an HTTP request and validates its DTO.
6. EmployeeService applies business rules and runs inside a transaction.
7. EmployeeRepository uses Spring Data JPA/Hibernate to query or update the database.
8. The response is mapped to a DTO and returned with the appropriate HTTP status.
9. The AOP aspect logs eligible service method execution.
10. Tests verify important behavior without requiring every check to be performed manually.

## Local demo rules

- The default local profile uses an in-memory H2 database.
- Demo users: admin / admin123 and reader / reader123.
- Admin can create, update and delete employees; reader is limited to permitted read operations.
- Employee email must be unique.
- Employee salary must satisfy the request validation rules.
- An employee must reference an existing department.
- Employee listing supports filtering, pagination and an allow-listed sort field.
- Repeating an Idempotency-Key with the same request reuses the stored response in this process; using the same key with
  a different request is rejected.
- These are learning/demo rules, not a production identity or persistence setup.

## Run

The Maven build is defined by the repository-root `pom.xml`; Week 3 does not need a separate nested Maven project.

Use JDK 21 and Maven. Open the **repository root** (`java-training/pom.xml`) as the Maven project. Week 3 uses the root
Maven build so IntelliJ resolves Spring Security, JWT, Flyway and test dependencies. Then run these commands from the
repository root:

```bash
mvn clean test
mvn spring-boot:run
```

Base URL: `http://localhost:8080`

- Swagger UI: `http://localhost:8080/swagger-ui/index.html`
- Health: `http://localhost:8080/actuator/health`
- H2 console: `http://localhost:8080/h2-console`

The local profile is selected by default. For PostgreSQL, configure `DB_URL`, `DB_USERNAME` and `DB_PASSWORD`, then
activate the dev profile. Production additionally requires a strong `JWT_SECRET`. Never use the demo credentials or
fallback JWT key in production.

### Use MySQL Workbench (persistent local database)

1. Start your local MySQL Server and connect to it from MySQL Workbench.
2. Run this once in a Workbench SQL tab:

```sql
CREATE DATABASE week3db;
```

3. In IntelliJ, open **Run → Edit Configurations → Main** and set **Program arguments** to:

```text
--spring.profiles.active=mysql
```

4. Set the Run Configuration environment variables (do not commit your password):

```text
DB_USERNAME=root
DB_PASSWORD=your_mysql_password
```

5. Run `week_3.Main`. Flyway creates the `departments`, `employees` and `attendance` tables in `week3db`. Refresh the
   Schemas panel in Workbench to see them.

The default `local` profile still uses H2. The separate `mysql` profile uses MySQL Connector/J and a MySQL-specific
Flyway migration. Hibernate uses `ddl-auto=validate`, so Flyway owns schema creation and Hibernate checks that the
entity mappings match it.

## Hands-on experiments

- Change the ClockConsumer qualifier and observe which Clock bean Spring injects.
- Change the active profile and compare the datasource/configuration selected at startup.
- Turn the attendance feature property off and observe the conditional configuration behavior.
- Call the employee API with valid and invalid DTOs; compare successful responses with validation errors.
- Create multiple employees and use pagination, filtering and sorting.
- Send the same Idempotency-Key and payload twice; verify the second request does not create a second employee. Reuse
  the key with a different payload and observe the rejection.
- Compare SQL logs for employee listing and explain how the EntityGraph fetch plan avoids the demonstrated department
  N+1 query.
- Trigger a stale update in two transactions and explain optimistic locking through the entity version.
- Use the salary update method to inspect the pessimistic write-lock query.
- Log in as reader and admin; compare the authorization result for a write endpoint.
- Run the tests, intentionally break one expected behavior, observe the failure, then restore the implementation.

## Design notes

- This is one integrated application, not five disconnected Day 11–15 demos. The same Employee, Department and
  Attendance domain is used throughout.
- Packages are organized by application responsibility, following the same one-project / subpackages / Main.java
  structure as Day 9–10's `payroll` project.
- Controllers handle HTTP concerns; services hold business rules and transaction boundaries; repositories handle
  persistence.
- DTOs are API contracts. JPA entities are not returned directly from controllers.
- JPQL refers to entity and property names; native SQL refers to database table and column names.
- EntityGraph addresses the employee-to-department fetch pattern shown here; it is not a universal fix for every N+1
  query.
- JWT is signed, not encrypted. Do not place secrets in its payload.
- The demo idempotency registry is in-memory and process-local. Production idempotency requires durable storage, expiry
  and coordination across application instances.
- Testcontainers dependencies are included for a future real-PostgreSQL integration-test exercise; the current tests do
  not claim to run a Testcontainers database.
- JaCoCo creates a coverage report during `mvn verify` at `target/site/jacoco/index.html`.

## Learning sequence

Use `RUNBOOK.md` for the file-by-file Day 11–15 execution sequence and `CODE_CHECKPOINTS.md` to locate each concept in
the source code. For every concept, run it, inspect the behavior, explain the code in your own words and complete the
hands-on experiment before moving on.


---

# Week 4 Addendum: Employee & HR Management Backend

Week 4 lives at `src/main/java/week_4`, alongside `week_3` and the other day/week packages. It follows the repository's shared Maven project structure and has no nested `pom.xml`. The copied Week 3 code, comments and file layout are retained as the starting point; new HR workflows are added in Week 4. Week 3 in the repository is not changed.

## Week 4 additions

- Leave applications with PENDING, APPROVED and REJECTED states.
- Admin approval/rejection endpoints with role-based authorization.
- Monthly payroll generation using employee salary and approved UNPAID leave days.
- Payroll records persisted once per employee and month; rerunning a month recalculates that record.
- Persistent audit records in `audit_logs`, written in a separate transaction.
- Basic Redis caching for employee detail and department listing, with cache eviction on writes.
- Asynchronous notification events for leave submission/decisions and payroll generation.
- Swagger/OpenAPI documentation remains available through springdoc.

## Run Week 4

Open the repository root (`java-training/pom.xml`) as the Maven project in IntelliJ, using JDK 21. Configure MySQL and Redis, then run `week_4.Main` from IntelliJ. From the terminal, run `mvn spring-boot:run` (the root `pom.xml` now selects `week_4.Main` as the default Spring Boot entry point).

Create the database once:

```sql
CREATE DATABASE week4db;
```

Configure `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`, `REDIS_HOST` and `REDIS_PORT` as environment variables. The copied MySQL properties retain the original Week 3 defaults except for the database name, which is now `week4db`.

Redis is intentionally used only through Spring Cache; the default local connection is `localhost:6379`. Start a local Redis server before using cached endpoints.

Demo login remains `admin / admin123` or `reader / reader123`. The demo users are in-memory identities inherited from the Week 3 base. They are learning credentials and must be replaced by a persistent identity provider before production.

## New endpoints

| Method | Endpoint | Access | Purpose |
|---|---|---|---|
| POST | `/api/v1/leaves` | USER, ADMIN | Apply for leave |
| GET | `/api/v1/leaves/employee/{employeeId}` | USER, ADMIN | List an employee's leave |
| GET | `/api/v1/leaves/pending` | ADMIN | Review pending leave |
| PATCH | `/api/v1/leaves/{id}/approve` | ADMIN | Approve leave |
| PATCH | `/api/v1/leaves/{id}/reject` | ADMIN | Reject leave |
| POST | `/api/v1/payroll/generate?employeeId=1&year=2026&month=12` | ADMIN | Generate monthly payroll |
| GET | `/api/v1/payroll/employee/{employeeId}` | ADMIN | View payroll history |
| GET | `/api/v1/audit` | ADMIN | View audit history |

Payroll calculation in this learning project uses a simple monthly proration: gross monthly salary divided by the number of calendar days in the month, multiplied by approved unpaid leave days. It does not yet model tax, PF, bonuses, overtime, holidays or statutory payroll rules.

Leave endpoints accept an employee ID in the request. The inherited demo authentication does not yet map a logged-in USER identity to a specific employee record; enforce ownership checks before using this as a real HR system.

No unit or integration test source files have been added, and no tests are run as part of this Week 4 setup.
