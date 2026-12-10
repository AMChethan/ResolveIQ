-- V2: Safe additive columns, performance indexes, and default system settings

ALTER TABLE users ADD COLUMN IF NOT EXISTS active BOOLEAN NOT NULL DEFAULT TRUE;

ALTER TABLE tickets ADD COLUMN IF NOT EXISTS priority VARCHAR(30) NOT NULL DEFAULT 'MEDIUM';
ALTER TABLE tickets ADD COLUMN IF NOT EXISTS category VARCHAR(100);
ALTER TABLE tickets ADD COLUMN IF NOT EXISTS resolution_notes TEXT;
ALTER TABLE tickets ADD COLUMN IF NOT EXISTS updated_at TIMESTAMP;
ALTER TABLE tickets ADD COLUMN IF NOT EXISTS resolved_at TIMESTAMP;

ALTER TABLE ai_analyses ADD COLUMN IF NOT EXISTS status VARCHAR(30) NOT NULL DEFAULT 'COMPLETED';
ALTER TABLE ai_analyses ADD COLUMN IF NOT EXISTS error_message VARCHAR(1000);
ALTER TABLE ai_analyses ADD COLUMN IF NOT EXISTS retry_count INTEGER NOT NULL DEFAULT 0;
ALTER TABLE ai_analyses ADD COLUMN IF NOT EXISTS updated_at TIMESTAMP;

CREATE TABLE IF NOT EXISTS system_settings (
    id BIGSERIAL PRIMARY KEY,
    setting_key VARCHAR(100) NOT NULL UNIQUE,
    setting_value VARCHAR(500) NOT NULL,
    description VARCHAR(500),
    updated_at TIMESTAMP
);

-- Indexes for common queries and foreign key lookups
CREATE INDEX IF NOT EXISTS idx_tickets_created_by ON tickets(created_by);
CREATE INDEX IF NOT EXISTS idx_tickets_status ON tickets(status);
CREATE INDEX IF NOT EXISTS idx_tickets_priority ON tickets(priority);
CREATE INDEX IF NOT EXISTS idx_ticket_assignments_ticket_id ON ticket_assignments(ticket_id);
CREATE INDEX IF NOT EXISTS idx_ticket_assignments_assigned_to ON ticket_assignments(assigned_to);
CREATE INDEX IF NOT EXISTS idx_ticket_comments_ticket_id ON ticket_comments(ticket_id);
CREATE INDEX IF NOT EXISTS idx_ticket_history_ticket_id ON ticket_history(ticket_id);
CREATE INDEX IF NOT EXISTS idx_team_memberships_team_id ON team_memberships(team_id);
CREATE INDEX IF NOT EXISTS idx_knowledge_embeddings_doc_id ON knowledge_embeddings(knowledge_document_id);

-- Default enterprise settings
INSERT INTO system_settings (setting_key, setting_value, description, updated_at)
VALUES
    ('ai.auto_analyze_on_create', 'true', 'Automatically trigger asynchronous AI analysis when a ticket is created', CURRENT_TIMESTAMP),
    ('tickets.default_priority', 'MEDIUM', 'Default priority assigned when a ticket is created without an explicit priority', CURRENT_TIMESTAMP),
    ('teams.default_max_workload', '10', 'Default maximum active ticket capacity for newly added support engineers', CURRENT_TIMESTAMP),
    ('rag.similarity_threshold', '0.25', 'Minimum cosine similarity score required for RAG knowledge retrieval', CURRENT_TIMESTAMP)
ON CONFLICT (setting_key) DO NOTHING;
