
USE week3db;

-- Delete child records first
DELETE FROM attendance;

-- Then employees
DELETE FROM employees;

-- Finally departments
DELETE FROM departments;

-- Reset auto-increment counters
ALTER TABLE attendance AUTO_INCREMENT = 1;
ALTER TABLE employees AUTO_INCREMENT = 1;
ALTER TABLE departments AUTO_INCREMENT = 1;
