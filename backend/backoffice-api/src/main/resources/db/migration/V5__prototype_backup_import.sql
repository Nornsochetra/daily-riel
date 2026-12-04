ALTER TABLE users ADD COLUMN finance_revision BIGINT NOT NULL DEFAULT 0;
CREATE TABLE backup_imports (
    user_id BIGINT PRIMARY KEY REFERENCES users(id) ON DELETE CASCADE,
    preview_id UUID,
    preview_hash VARCHAR(64),
    preview_revision BIGINT,
    confirmed_id UUID,
    source_hash VARCHAR(64),
    source_file BYTEA
);
