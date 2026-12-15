-- The app never removes a row. Deleting means filling in deleted_at (and deleted_by, when a person did it).
-- Removing or deactivating an OWNER is done here in the database only, see docs/Phase1.md.
ALTER TABLE app_user             ADD COLUMN deleted_at timestamptz, ADD COLUMN deleted_by bigint REFERENCES app_user (id);
ALTER TABLE user_token           ADD COLUMN deleted_at timestamptz, ADD COLUMN deleted_by bigint REFERENCES app_user (id);
ALTER TABLE place                ADD COLUMN deleted_at timestamptz, ADD COLUMN deleted_by bigint REFERENCES app_user (id);
ALTER TABLE dog_world_properties ADD COLUMN deleted_at timestamptz, ADD COLUMN deleted_by bigint REFERENCES app_user (id);

UPDATE app_user SET deleted_at = now() WHERE status = 'DELETED';

-- A deleted row must not stop a new one from using the same email or short name.
ALTER TABLE app_user DROP CONSTRAINT app_user_email_key;
CREATE UNIQUE INDEX app_user_email_idx ON app_user (email) WHERE deleted_at IS NULL;
ALTER TABLE place DROP CONSTRAINT place_slug_key;
CREATE UNIQUE INDEX place_slug_idx ON place (slug) WHERE deleted_at IS NULL;

-- Deleted tokens pile up, so the indexes used on every request leave them out.
DROP INDEX user_token_user_idx;
DROP INDEX user_token_family_idx;
DROP INDEX user_token_expires_idx;
CREATE INDEX user_token_user_idx ON user_token (user_id) WHERE deleted_at IS NULL;
CREATE INDEX user_token_family_idx ON user_token (family_id) WHERE deleted_at IS NULL;
CREATE INDEX user_token_expires_idx ON user_token (expires_at) WHERE deleted_at IS NULL;
