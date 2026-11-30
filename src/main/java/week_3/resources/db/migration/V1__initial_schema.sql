CREATE TABLE departments (
                             id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
                             name VARCHAR(80) NOT NULL UNIQUE
);

CREATE TABLE employees (
                           id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
                           name VARCHAR(100) NOT NULL,
                           email VARCHAR(160) NOT NULL UNIQUE,
                           salary DECIMAL(12,2) NOT NULL,
                           department_id BIGINT NOT NULL,
                           version BIGINT NOT NULL DEFAULT 0,
                           CONSTRAINT fk_employee_department
                               FOREIGN KEY (department_id) REFERENCES departments(id)
);

CREATE TABLE attendance (
                            id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
                            employee_id BIGINT NOT NULL,
                            attendance_date DATE NOT NULL,
                            status VARCHAR(16) NOT NULL,
                            CONSTRAINT uk_attendance_employee_date
                                UNIQUE (employee_id, attendance_date),
                            CONSTRAINT fk_attendance_employee
                                FOREIGN KEY (employee_id) REFERENCES employees(id)
);