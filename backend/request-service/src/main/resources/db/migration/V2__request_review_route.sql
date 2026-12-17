ALTER TABLE employee_requests ADD COLUMN requester_role VARCHAR(20) NOT NULL DEFAULT 'COLLABORATOR';
ALTER TABLE employee_requests ADD CONSTRAINT request_requester_role CHECK (requester_role IN ('COLLABORATOR','MANAGER'));
ALTER TABLE employee_requests ALTER COLUMN requester_role DROP DEFAULT;
