CREATE TABLE departments (
 id UUID PRIMARY KEY,
 name VARCHAR(120) NOT NULL,
 active BOOLEAN NOT NULL DEFAULT TRUE
);
CREATE UNIQUE INDEX departments_name_unique ON departments (lower(name));
