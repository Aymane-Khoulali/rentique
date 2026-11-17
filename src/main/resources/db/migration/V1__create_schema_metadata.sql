-- Rentique database migration V1
-- Purpose: Verify version-controlled schema management.
-- Application entities will be created in subsequent migrations.

CREATE TABLE schema_metadata (
    id BIGINT NOT NULL AUTO_INCREMENT,
    metadata_key VARCHAR(100) NOT NULL,
    metadata_value VARCHAR(255) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,

    PRIMARY KEY (id),
    CONSTRAINT uq_schema_metadata_key UNIQUE (metadata_key)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
