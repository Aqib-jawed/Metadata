-- V1__create_metadata_objects.sql
-- Creates the core metadata_objects table for tracking versioned artifacts.

CREATE TABLE metadata_objects (
    id          UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    namespace   VARCHAR(100) NOT NULL,
    type        VARCHAR(100) NOT NULL,
    name        VARCHAR(255) NOT NULL,
    description TEXT,
    created_by  VARCHAR(100) NOT NULL,
    created_at  TIMESTAMP NOT NULL DEFAULT now(),
    updated_at  TIMESTAMP NOT NULL DEFAULT now(),
    is_active   BOOLEAN DEFAULT true,
    CONSTRAINT uq_namespace_type_name UNIQUE (namespace, type, name)
);

COMMENT ON TABLE metadata_objects IS 'Tracks all registered metadata artifacts across namespaces and types.';
COMMENT ON COLUMN metadata_objects.namespace IS 'Logical namespace grouping, e.g. salesforce, config, workflow.';
COMMENT ON COLUMN metadata_objects.type IS 'Metadata type, e.g. FieldDefinition, PageLayout, WorkflowRule.';
COMMENT ON COLUMN metadata_objects.is_active IS 'Soft-delete flag; false means the object has been logically deleted.';
