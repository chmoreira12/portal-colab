CREATE TABLE request_submissions (
    employee_id UUID NOT NULL,
    submission_key UUID NOT NULL,
    payload_hash BYTEA NOT NULL,
    request_id UUID REFERENCES employee_requests(id) ON DELETE CASCADE,
    PRIMARY KEY (employee_id, submission_key)
);
