CREATE TABLE app_user (
    id                 bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    email              citext      NOT NULL UNIQUE,
    password_hash      text        NOT NULL,
    display_name       text        NOT NULL,
    role               text        NOT NULL CHECK (role IN ('OWNER', 'ADMIN', 'USER')),
    status             text        NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'DISABLED', 'DELETED')),
    -- Raised to make every access token issued earlier stop working on admin calls.
    token_version      integer     NOT NULL DEFAULT 0,
    email_verified_at  timestamptz,
    adult_confirmed_at timestamptz,
    saved_items        jsonb       NOT NULL DEFAULT '[]',
    last_login_at      timestamptz,
    failed_logins      integer     NOT NULL DEFAULT 0,
    locked_until       timestamptz,
    created_at         timestamptz NOT NULL DEFAULT now()
);

-- One-time and refresh tokens. Only a SHA-256 hash of each token is stored.
CREATE TABLE user_token (
    id          bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    user_id     bigint      NOT NULL REFERENCES app_user (id) ON DELETE CASCADE,
    purpose     text        NOT NULL CHECK (purpose IN ('VERIFY_EMAIL', 'RESET_PASSWORD', 'REFRESH')),
    token_hash  text        NOT NULL UNIQUE,
    expires_at  timestamptz NOT NULL,
    used_at     timestamptz,
    -- REFRESH only: tokens that replaced one another share a family.
    family_id   uuid,
    remember_me boolean     NOT NULL DEFAULT false,
    created_at  timestamptz NOT NULL DEFAULT now()
);

CREATE INDEX user_token_user_idx ON user_token (user_id);
CREATE INDEX user_token_family_idx ON user_token (family_id);
