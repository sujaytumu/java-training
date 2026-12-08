
CREATE TABLE leave_requests
(
    id           BIGINT       NOT NULL AUTO_INCREMENT,
    employee_id  BIGINT       NOT NULL,
    start_date   DATE         NOT NULL,
    end_date     DATE         NOT NULL,
    reason       VARCHAR(500) NOT NULL,
    leave_type   VARCHAR(16)  NOT NULL,
    status       VARCHAR(16)  NOT NULL,
    applied_at   TIMESTAMP    NOT NULL,
    approved_by  VARCHAR(120),
    decision_at  TIMESTAMP,
    PRIMARY KEY (id),
    CONSTRAINT fk_leave_employee
        FOREIGN KEY (employee_id) REFERENCES employees (id)
) ENGINE=InnoDB;


CREATE TABLE payroll_records
(
    id                 BIGINT         NOT NULL AUTO_INCREMENT,
    employee_id        BIGINT         NOT NULL,
    salary_month       VARCHAR(7)     NOT NULL,
    gross_salary       DECIMAL(12, 2) NOT NULL,
    unpaid_leave_days  INT            NOT NULL,
    deductions         DECIMAL(12, 2) NOT NULL,
    net_salary         DECIMAL(12, 2) NOT NULL,
    generated_at       TIMESTAMP      NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_payroll_employee_month UNIQUE (employee_id, salary_month),
    CONSTRAINT fk_payroll_employee
        FOREIGN KEY (employee_id) REFERENCES employees (id)
) ENGINE=InnoDB;


CREATE TABLE audit_logs
(
    id          BIGINT        NOT NULL AUTO_INCREMENT,
    action      VARCHAR(80)   NOT NULL,
    entity_type VARCHAR(80)   NOT NULL,
    entity_id   BIGINT,
    details     VARCHAR(1000),
    created_at  TIMESTAMP     NOT NULL,
    PRIMARY KEY (id)
) ENGINE=InnoDB;
