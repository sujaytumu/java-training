CREATE TABLE departments
(
    id   BIGINT      NOT NULL AUTO_INCREMENT,
    name VARCHAR(80) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_departments_name UNIQUE (name)
) ENGINE=InnoDB;

CREATE TABLE employees
(
    id            BIGINT         NOT NULL AUTO_INCREMENT,
    name          VARCHAR(100)   NOT NULL,
    email         VARCHAR(160)   NOT NULL,
    salary        DECIMAL(12, 2) NOT NULL,
    department_id BIGINT         NOT NULL,
    version       BIGINT         NOT NULL DEFAULT 0,
    PRIMARY KEY (id),
    CONSTRAINT uk_employees_email UNIQUE (email),
    CONSTRAINT fk_employees_department
        FOREIGN KEY (department_id) REFERENCES departments (id)
) ENGINE=InnoDB;

CREATE TABLE attendance
(
    id              BIGINT      NOT NULL AUTO_INCREMENT,
    employee_id     BIGINT      NOT NULL,
    attendance_date DATE        NOT NULL,
    status          VARCHAR(16) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_attendance_employee_date UNIQUE (employee_id, attendance_date),
    CONSTRAINT fk_attendance_employee
        FOREIGN KEY (employee_id) REFERENCES employees (id)
) ENGINE=InnoDB;
