ALTER TABLE employees ADD COLUMN active BOOLEAN NOT NULL DEFAULT TRUE;
DROP INDEX employees_one_manager_per_department;
CREATE UNIQUE INDEX employees_one_manager_per_department ON employees(department_id) WHERE role = 'MANAGER' AND active;
