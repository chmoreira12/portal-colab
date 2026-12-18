CREATE TABLE portal_documents (
    id UUID PRIMARY KEY,
    title VARCHAR(150) NOT NULL,
    content BYTEA NOT NULL,
    size_bytes BIGINT NOT NULL CHECK (size_bytes BETWEEN 5 AND 5242880),
    published_by UUID NOT NULL,
    published_at TIMESTAMP WITH TIME ZONE NOT NULL,
    deactivated_by UUID,
    deactivated_at TIMESTAMP WITH TIME ZONE,
    CHECK (size_bytes = octet_length(content)),
    CHECK ((deactivated_by IS NULL) = (deactivated_at IS NULL))
);
CREATE INDEX portal_documents_published_at_idx ON portal_documents(published_at DESC);
