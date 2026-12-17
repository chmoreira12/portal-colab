CREATE TABLE request_outbox (
    id UUID PRIMARY KEY,
    request_id UUID NOT NULL REFERENCES employee_requests(id),
    event_type VARCHAR(30) NOT NULL,
    recipient_id UUID,
    recipient_role VARCHAR(20),
    created_at TIMESTAMPTZ NOT NULL,
    published_at TIMESTAMPTZ,
    CHECK ((recipient_id IS NOT NULL AND recipient_role IS NULL)
        OR (recipient_id IS NULL AND recipient_role = 'ADMIN' AND recipient_role IS NOT NULL))
);
CREATE INDEX request_outbox_pending ON request_outbox(created_at, id) WHERE published_at IS NULL;
