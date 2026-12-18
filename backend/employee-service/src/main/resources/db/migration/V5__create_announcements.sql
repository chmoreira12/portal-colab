CREATE TABLE announcements (
    id UUID PRIMARY KEY,
    title VARCHAR(150) NOT NULL,
    body VARCHAR(4000) NOT NULL,
    published_by UUID NOT NULL,
    published_at TIMESTAMP WITH TIME ZONE NOT NULL,
    deactivated_by UUID,
    deactivated_at TIMESTAMP WITH TIME ZONE,
    CHECK ((deactivated_by IS NULL) = (deactivated_at IS NULL))
);
CREATE INDEX announcements_published_at_idx ON announcements(published_at DESC);
