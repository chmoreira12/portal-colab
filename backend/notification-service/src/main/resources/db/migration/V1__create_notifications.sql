CREATE TABLE notifications (
    event_id UUID PRIMARY KEY,
    request_id UUID NOT NULL,
    event_type VARCHAR(30) NOT NULL CHECK (event_type IN ('REQUEST_CREATED','REQUEST_APPROVED','REQUEST_REJECTED')),
    recipient_id UUID,
    recipient_role VARCHAR(20),
    occurred_at TIMESTAMPTZ NOT NULL,
    CHECK ((recipient_id IS NOT NULL AND recipient_role IS NULL)
        OR (recipient_id IS NULL AND recipient_role IS NOT NULL AND recipient_role='ADMIN'))
);
CREATE INDEX notifications_recipient ON notifications(recipient_id, occurred_at DESC);
CREATE INDEX notifications_role ON notifications(recipient_role, occurred_at DESC);
CREATE TABLE notification_reads (
    event_id UUID NOT NULL REFERENCES notifications(event_id),
    reader_id UUID NOT NULL,
    read_at TIMESTAMPTZ NOT NULL,
    PRIMARY KEY (event_id, reader_id)
);
