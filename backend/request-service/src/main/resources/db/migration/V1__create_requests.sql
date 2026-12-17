CREATE TABLE employee_requests (
    id UUID PRIMARY KEY,
    employee_id UUID NOT NULL,
    department_id UUID NOT NULL,
    type VARCHAR(30) NOT NULL CHECK (type IN ('VACATION','PATERNITY_LEAVE','MATERNITY_LEAVE','HEALTH_LEAVE')),
    status VARCHAR(20) NOT NULL CHECK (status IN ('SUBMITTED','APPROVED','REJECTED')),
    justification VARCHAR(500),
    submitted_at TIMESTAMPTZ NOT NULL,
    reviewer_id UUID,
    reviewed_at TIMESTAMPTZ,
    opinion VARCHAR(500),
    version BIGINT NOT NULL DEFAULT 0,
    CHECK ((status = 'SUBMITTED' AND reviewer_id IS NULL AND reviewed_at IS NULL AND opinion IS NULL)
        OR (status <> 'SUBMITTED' AND reviewer_id IS NOT NULL AND reviewed_at IS NOT NULL AND opinion IS NOT NULL))
);
CREATE TABLE request_periods (
    request_id UUID NOT NULL REFERENCES employee_requests(id),
    period_index INTEGER NOT NULL,
    start_date DATE NOT NULL,
    end_date DATE NOT NULL,
    PRIMARY KEY (request_id, period_index),
    CHECK (end_date >= start_date)
);
CREATE INDEX requests_employee_date ON employee_requests(employee_id, submitted_at DESC);
CREATE INDEX requests_department_status ON employee_requests(department_id, status);
