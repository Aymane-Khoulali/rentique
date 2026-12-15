-- Serialize settings writes, including first-time setup on an empty agency.
INSERT INTO schema_metadata (metadata_key, metadata_value)
VALUES ('agency_settings_write_lock', '1');
