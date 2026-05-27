-- V2__create_metadata_versions.sql
-- Immutable version history table; versions are never updated or deleted.

CREATE TABLE metadata_versions (
    id             UUID    PRIMARY KEY DEFAULT gen_random_uuid(),
    object_id      UUID    NOT NULL REFERENCES metadata_objects(id),
    version_number INTEGER NOT NULL,
    payload        JSONB   NOT NULL,
    checksum       VARCHAR(64) NOT NULL,
    change_summary TEXT,
    created_by     VARCHAR(100) NOT NULL,
    created_at     TIMESTAMP NOT NULL DEFAULT now(),
    is_rollback    BOOLEAN DEFAULT false,
    rollback_from  INTEGER,
    CONSTRAINT uq_object_version UNIQUE (object_id, version_number)
);

CREATE INDEX idx_versions_object_desc ON metadata_versions (object_id, version_number DESC);

COMMENT ON TABLE metadata_versions IS 'Immutable version history for each metadata object. Never update or delete rows here.';
COMMENT ON COLUMN metadata_versions.checksum IS 'SHA-256 of the canonical (sorted-keys) JSON payload string.';
COMMENT ON COLUMN metadata_versions.is_rollback IS 'True when this version was created by a rollback operation.';
COMMENT ON COLUMN metadata_versions.rollback_from IS 'Source version number when is_rollback is true.';
