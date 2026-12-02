-- Permission status (ACTIVE/INACTIVE/DISABLED/REMOVED). Existing rows default to ACTIVE.
ALTER TABLE permissions ADD COLUMN IF NOT EXISTS status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE';
ALTER TABLE permissions_AUD ADD COLUMN IF NOT EXISTS status VARCHAR(20);
CREATE INDEX IF NOT EXISTS idx_permissions_status ON permissions(status);
