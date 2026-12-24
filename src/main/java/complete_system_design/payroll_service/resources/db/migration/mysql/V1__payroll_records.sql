-- payroll-service owns this table.
-- employee_id is a PLAIN NUMBER: there is NO foreign key, because the employees table lives in hr-core's database.
-- employee_name is a snapshot of the name at the time payroll was generated.
CREATE TABLE payroll_records (
    id                BIGINT         NOT NULL AUTO_INCREMENT,
    employee_id       BIGINT         NOT NULL,
    employee_name     VARCHAR(100)   NOT NULL,
    salary_month      VARCHAR(7)     NOT NULL,
    gross_salary      DECIMAL(12, 2) NOT NULL,
    unpaid_leave_days INT            NOT NULL,
    deductions        DECIMAL(12, 2) NOT NULL,
    net_salary        DECIMAL(12, 2) NOT NULL,
    generated_at      TIMESTAMP      NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_payroll_employee_month UNIQUE (employee_id, salary_month)
) ENGINE=InnoDB;
