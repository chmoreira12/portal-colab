CREATE TABLE positions (
 id UUID PRIMARY KEY,
 name VARCHAR(120) NOT NULL,
 active BOOLEAN NOT NULL DEFAULT TRUE
);
CREATE UNIQUE INDEX positions_name_unique ON positions (lower(name));
