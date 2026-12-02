-- Many-to-many link between permissions and modules_privileges_mapping pairs.
-- endpoints holds a comma-separated list of METHOD:PATH entries, e.g.
--   GET:/api/v1/users,POST:/api/v1/users
CREATE TABLE IF NOT EXISTS modules_privileges_mapping_permission_mapping (
    id BIGSERIAL PRIMARY KEY,
    permission_id BIGINT NOT NULL,
    module_id BIGINT NOT NULL,
    privilege_id BIGINT NOT NULL,
    endpoints VARCHAR(1000),
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMP NOT NULL DEFAULT NOW(),
    created_by VARCHAR(100),
    updated_by VARCHAR(100),
    CONSTRAINT uq_mpmperm_permission_pair UNIQUE (permission_id, module_id, privilege_id),
    CONSTRAINT fk_mpmperm_permission FOREIGN KEY (permission_id) REFERENCES permissions(id),
    CONSTRAINT fk_mpmperm_module FOREIGN KEY (module_id) REFERENCES modules(id),
    CONSTRAINT fk_mpmperm_privilege FOREIGN KEY (privilege_id) REFERENCES privileges(id),
    CONSTRAINT fk_mpmperm_pair FOREIGN KEY (module_id, privilege_id)
        REFERENCES modules_privileges_mapping(module_id, privilege_id)
);
CREATE INDEX IF NOT EXISTS idx_mpmperm_permission ON modules_privileges_mapping_permission_mapping(permission_id);
CREATE INDEX IF NOT EXISTS idx_mpmperm_pair ON modules_privileges_mapping_permission_mapping(module_id, privilege_id);

CREATE TABLE IF NOT EXISTS modules_privileges_mapping_permission_mapping_AUD (
    id BIGINT NOT NULL,
    rev BIGINT NOT NULL,
    revtype SMALLINT,
    active BOOLEAN,
    created_at TIMESTAMP(6),
    created_by VARCHAR(100),
    updated_at TIMESTAMP(6),
    updated_by VARCHAR(100),
    permission_id BIGINT,
    module_id BIGINT,
    privilege_id BIGINT,
    endpoints VARCHAR(1000),
    PRIMARY KEY (rev, id)
);
ALTER TABLE modules_privileges_mapping_permission_mapping_AUD
    ADD CONSTRAINT fk_mpmperm_aud_rev FOREIGN KEY (rev) REFERENCES revinfo;
