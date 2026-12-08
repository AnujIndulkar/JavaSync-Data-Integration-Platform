
ALTER TABLE source_configs
    ADD COLUMN owner_id BIGINT NULL;

CREATE INDEX idx_source_configs_owner_id
    ON source_configs(owner_id);

ALTER TABLE source_configs
    ADD CONSTRAINT fk_source_configs_owner
        FOREIGN KEY (owner_id)
            REFERENCES app_users(id);
