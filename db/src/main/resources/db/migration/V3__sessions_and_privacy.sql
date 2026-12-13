-- Which privacy notice the user accepted, and when.
ALTER TABLE app_user
    ADD COLUMN privacy_notice_version text,
    ADD COLUMN privacy_accepted_at    timestamptz;

-- REFRESH only: what the "signed-in devices" list shows.
ALTER TABLE user_token
    ADD COLUMN user_agent         text,
    ADD COLUMN ip                 text,
    ADD COLUMN session_started_at timestamptz;

-- Sign-ins made before this migration have no start time, so they end here.
DELETE FROM user_token WHERE purpose = 'REFRESH';

CREATE INDEX user_token_expires_idx ON user_token (expires_at);
