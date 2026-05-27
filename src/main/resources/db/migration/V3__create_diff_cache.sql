-- V3__create_diff_cache.sql
-- Caches computed diffs to avoid redundant recomputation between version pairs.

CREATE TABLE diff_cache (
    id           UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    object_id    UUID NOT NULL REFERENCES metadata_objects(id),
    version_from INTEGER NOT NULL,
    version_to   INTEGER NOT NULL,
    diff_result  JSONB NOT NULL,
    computed_at  TIMESTAMP NOT NULL DEFAULT now(),
    CONSTRAINT uq_diff_cache UNIQUE (object_id, version_from, version_to)
);

CREATE INDEX idx_diff_cache_lookup ON diff_cache (object_id, version_from, version_to);

COMMENT ON TABLE diff_cache IS 'Memoized diff results for (object_id, version_from, version_to) triples.';
