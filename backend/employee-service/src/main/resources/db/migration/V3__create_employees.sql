CREATE TABLE employees (
 id UUID PRIMARY KEY,
 email VARCHAR(254) NOT NULL UNIQUE,
 full_name VARCHAR(150) NOT NULL,
 cpf VARCHAR(11) NOT NULL UNIQUE,
 registration VARCHAR(40) NOT NULL UNIQUE,
 role VARCHAR(20) NOT NULL CHECK (role IN ('MANAGER','COLLABORATOR')),
 department_id UUID NOT NULL REFERENCES departments(id),
 position_id UUID NOT NULL REFERENCES positions(id),
 provisioned BOOLEAN NOT NULL DEFAULT FALSE
);
CREATE UNIQUE INDEX employees_one_manager_per_department ON employees(department_id) WHERE role = 'MANAGER';
